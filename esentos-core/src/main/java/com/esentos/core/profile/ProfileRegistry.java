package com.esentos.core.profile;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * In-memory profile index used by runtime entry points.
 *
 * @author ESentOS Team
 */
public class ProfileRegistry {

  private final Map<String, Profile> profilesByName = new LinkedHashMap<>();

  public ProfileRegistry(Collection<Profile> profiles) {
    for (Profile profile : profiles) {
      profilesByName.put(profile.name(), profile);
    }
  }

  public Optional<Profile> find(String name) {
    return Optional.ofNullable(profilesByName.get(name));
  }

  public Profile get(String name) {
    Profile profile = profilesByName.get(name);
    if (profile == null) {
      throw new ProfileLoadException("Profile not found: " + name);
    }
    return profile;
  }

  public Collection<Profile> all() {
    return profilesByName.values();
  }
}
