package com.esentos.domain;

import java.util.List;

/**
 * Principal identity and authorization context propagated through ESentOS requests.
 *
 * @author ESentOS Team
 */
public final class PrincipalContext {

  private final String principalId;
  private final String organizationId;
  private final List<String> roles;
  private final List<String> dataScopes;

  public PrincipalContext(
      String principalId, String organizationId, List<String> roles, List<String> dataScopes) {
    this.principalId = principalId;
    this.organizationId = organizationId;
    this.roles = roles == null ? List.of() : List.copyOf(roles);
    this.dataScopes = dataScopes == null ? List.of() : List.copyOf(dataScopes);
  }

  public String getPrincipalId() {
    return principalId;
  }

  public String getOrganizationId() {
    return organizationId;
  }

  public List<String> getRoles() {
    return List.copyOf(roles);
  }

  public List<String> getDataScopes() {
    return List.copyOf(dataScopes);
  }

  public boolean isAuthenticated() {
    return principalId != null && !principalId.isBlank();
  }
}
