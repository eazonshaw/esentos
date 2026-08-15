package com.esentos.core.profile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.yaml.snakeyaml.Yaml;

/**
 * Loads profile YAML files and keeps invalid files from blocking valid profiles.
 *
 * @author ESentOS Team
 */
public class ProfileLoader {

  private static final Logger LOGGER = LoggerFactory.getLogger(ProfileLoader.class);
  private static final String ENV_PLACEHOLDER_PREFIX = "${";
  private static final String ENV_PLACEHOLDER_SUFFIX = "}";
  private static final String CHANNEL_TYPE_WEBHOOK = "webhook";
  private static final String CHANNEL_TYPE_EMAIL = "email";
  private static final String CHANNEL_KEY_TYPE = "type";
  private static final String CHANNEL_KEY_URL = "url";
  private static final String CHANNEL_KEY_PASSWORD = "password";
  private static final String CHANNEL_KEY_HOST = "host";
  private static final String CHANNEL_KEY_FROM = "from";
  private static final String CHANNEL_KEY_TO = "to";

  private final Path profilesDirectory;
  private final Set<String> providerNames;
  private final EnvironmentResolver environmentResolver;
  private final Yaml yaml;

  public ProfileLoader(Path profilesDirectory, Set<String> providerNames) {
    this(profilesDirectory, providerNames, System::getenv);
  }

  public ProfileLoader(
      Path profilesDirectory, Set<String> providerNames, EnvironmentResolver environmentResolver) {
    this.profilesDirectory = profilesDirectory;
    this.providerNames = Set.copyOf(providerNames);
    this.environmentResolver = environmentResolver;
    this.yaml = new Yaml();
  }

  public List<Profile> loadAll() {
    if (Files.notExists(profilesDirectory)) {
      return List.of();
    }
    try (var paths = Files.list(profilesDirectory)) {
      return paths
          .filter(ProfileLoader::isYamlFile)
          .sorted()
          .map(this::loadSafely)
          .flatMap(List::stream)
          .toList();
    } catch (IOException e) {
      throw new UncheckedIOException("Failed to list profiles: " + profilesDirectory, e);
    }
  }

  public Profile load(Path profileFile) {
    try {
      Object parsed = yaml.load(Files.readString(profileFile));
      if (!(parsed instanceof Map<?, ?> parsedMap)) {
        throw new ProfileLoadException("Profile must be a YAML object: " + profileFile);
      }
      Map<String, Object> values = stringifyKeys(parsedMap);
      Profile profile = toProfile(values, profileFile);
      validate(profile, profileFile);
      return profile;
    } catch (IOException e) {
      throw new ProfileLoadException("Failed to read profile: " + profileFile, e);
    }
  }

  private List<Profile> loadSafely(Path profileFile) {
    try {
      return List.of(load(profileFile));
    } catch (RuntimeException e) {
      LOGGER.error("Ignoring invalid profile file");
      return List.of();
    }
  }

  private Profile toProfile(Map<String, Object> values, Path profileFile) {
    return new Profile(
        stringValue(values.get("name")),
        stringValue(values.get("description")),
        toIdentity(mapValue(values.get("identity"))),
        toProvider(mapValue(values.get("provider"))),
        stringList(values.get("tools")),
        stringList(values.get("skills")),
        stringList(values.get("mcp_servers")),
        stringList(values.get("channels")),
        notifyChannels(values.get("notify_channels"), profileFile),
        schedules(values.get("schedules")),
        stringList(values.get("bootstrap")),
        toSettings(mapValue(values.get("settings"))));
  }

  private List<Map<String, Object>> notifyChannels(Object value, Path profileFile) {
    List<Map<String, Object>> result = new ArrayList<>();
    for (Map<String, Object> channel : mapList(value)) {
      validateRawNotifyChannel(channel, profileFile);
      Map<String, Object> resolved = new LinkedHashMap<>();
      for (Map.Entry<String, Object> entry : channel.entrySet()) {
        resolved.put(entry.getKey(), resolveChannelValue(entry.getValue(), profileFile));
      }
      validateResolvedNotifyChannel(resolved, profileFile);
      result.add(resolved);
    }
    return List.copyOf(result);
  }

  private static void validateRawNotifyChannel(Map<String, Object> channel, Path profileFile) {
    Object password = channel.get(CHANNEL_KEY_PASSWORD);
    if (password != null && isPlaintextPassword(password)) {
      throw new ProfileLoadException(
          "notify_channel password must use an environment placeholder: " + profileFile);
    }
  }

  private static void validateResolvedNotifyChannel(Map<String, Object> channel, Path profileFile) {
    String type = String.valueOf(channel.get(CHANNEL_KEY_TYPE));
    if (type.isBlank()) {
      throw new ProfileLoadException("notify_channel type is required: " + profileFile);
    }
    if (CHANNEL_TYPE_WEBHOOK.equals(type) && isBlank(valueOf(channel.get(CHANNEL_KEY_URL)))) {
      throw new ProfileLoadException("notify_channel webhook url is required: " + profileFile);
    }
    if (CHANNEL_TYPE_EMAIL.equals(type)) {
      if (isBlank(valueOf(channel.get(CHANNEL_KEY_HOST)))) {
        throw new ProfileLoadException("notify_channel email host is required: " + profileFile);
      }
      if (isBlank(valueOf(channel.get(CHANNEL_KEY_FROM)))) {
        throw new ProfileLoadException("notify_channel email from is required: " + profileFile);
      }
      if (isBlank(valueOf(channel.get(CHANNEL_KEY_TO)))) {
        throw new ProfileLoadException("notify_channel email to is required: " + profileFile);
      }
    }
  }

  private static boolean isPlaintextPassword(Object value) {
    if (!(value instanceof String raw)) {
      return true;
    }
    return !raw.startsWith(ENV_PLACEHOLDER_PREFIX) || !raw.endsWith(ENV_PLACEHOLDER_SUFFIX);
  }

  private Object resolveChannelValue(Object value, Path profileFile) {
    if (!(value instanceof String raw)) {
      return value;
    }
    if (!raw.startsWith(ENV_PLACEHOLDER_PREFIX) || !raw.endsWith(ENV_PLACEHOLDER_SUFFIX)) {
      return raw;
    }
    String key = raw.substring(2, raw.length() - 1);
    String resolved = environmentResolver.resolve(key);
    if (resolved == null) {
      throw new ProfileLoadException(
          "notify_channel environment placeholder unresolved: " + raw + " in " + profileFile);
    }
    return resolved;
  }

  private static String valueOf(Object value) {
    return value == null ? null : String.valueOf(value);
  }

  private void validate(Profile profile, Path profileFile) {
    if (isBlank(profile.name())) {
      throw new ProfileLoadException("Profile name is required: " + profileFile);
    }
    if (profile.provider() == null || isBlank(profile.provider().name())) {
      throw new ProfileLoadException("Profile provider.name is required: " + profile.name());
    }
    if (!providerNames.contains(profile.provider().name())) {
      throw new ProfileLoadException(
          "Profile "
              + profile.name()
              + " references unknown provider: "
              + profile.provider().name());
    }
    if (isBlank(profile.provider().model())) {
      throw new ProfileLoadException("Profile provider.model is required: " + profile.name());
    }
  }

  private Profile.Identity toIdentity(Map<String, Object> values) {
    return new Profile.Identity(
        stringValue(values.get("agent_name")), stringValue(values.get("prompt")));
  }

  private Profile.Provider toProvider(Map<String, Object> values) {
    if (values.isEmpty()) {
      return null;
    }
    return new Profile.Provider(
        stringValue(values.get("name")),
        stringValue(values.get("model")),
        doubleValue(values.get("temperature")));
  }

  private Profile.Settings toSettings(Map<String, Object> values) {
    return new Profile.Settings(
        integerValue(values.get("max_iterations")), integerValue(values.get("max_history_turns")));
  }

  private List<Profile.ScheduleConfig> schedules(Object value) {
    List<Profile.ScheduleConfig> result = new ArrayList<>();
    for (Map<String, Object> item : mapList(value)) {
      result.add(
          new Profile.ScheduleConfig(
              stringValue(item.get("name")),
              stringValue(item.get("cron")),
              stringValue(item.get("timezone")),
              stringValue(item.get("message"))));
    }
    return List.copyOf(result);
  }

  private static boolean isYamlFile(Path path) {
    Path fileName = path.getFileName();
    if (fileName == null) {
      return false;
    }
    String name = fileName.toString();
    return Files.isRegularFile(path) && (name.endsWith(".yaml") || name.endsWith(".yml"));
  }

  private String stringValue(Object value) {
    if (value == null) {
      return null;
    }
    return resolvePlaceholders(String.valueOf(value));
  }

  private String resolvePlaceholders(String value) {
    if (!value.startsWith(ENV_PLACEHOLDER_PREFIX) || !value.endsWith(ENV_PLACEHOLDER_SUFFIX)) {
      return value;
    }
    String key = value.substring(2, value.length() - 1);
    return environmentResolver.resolve(key);
  }

  private static Integer integerValue(Object value) {
    if (value == null) {
      return null;
    }
    if (value instanceof Number number) {
      return number.intValue();
    }
    return Integer.valueOf(String.valueOf(value));
  }

  private static Double doubleValue(Object value) {
    if (value == null) {
      return null;
    }
    if (value instanceof Number number) {
      return number.doubleValue();
    }
    return Double.valueOf(String.valueOf(value));
  }

  private static Map<String, Object> mapValue(Object value) {
    if (!(value instanceof Map<?, ?> map)) {
      return Collections.emptyMap();
    }
    return stringifyKeys(map);
  }

  private static List<String> stringList(Object value) {
    if (!(value instanceof List<?> list)) {
      return List.of();
    }
    return list.stream().map(String::valueOf).toList();
  }

  private static List<Map<String, Object>> mapList(Object value) {
    if (!(value instanceof List<?> list)) {
      return List.of();
    }
    List<Map<String, Object>> result = new ArrayList<>();
    for (Object item : list) {
      if (item instanceof Map<?, ?> map) {
        result.add(stringifyKeys(map));
      }
    }
    return List.copyOf(result);
  }

  private static Map<String, Object> stringifyKeys(Map<?, ?> map) {
    Map<String, Object> result = new LinkedHashMap<>();
    for (Map.Entry<?, ?> entry : map.entrySet()) {
      result.put(String.valueOf(entry.getKey()), entry.getValue());
    }
    return result;
  }

  private static boolean isBlank(String value) {
    return value == null || value.isBlank();
  }

  @FunctionalInterface
  public interface EnvironmentResolver {

    /**
     * Resolves one environment variable name.
     *
     * @param key environment variable name
     * @return environment variable value, or null when absent
     */
    String resolve(String key);
  }
}
