package com.wilkom.citymanagementapi.security;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

public class JwtRoleConverter implements Converter<Jwt, Collection<GrantedAuthority>> {

	@Override
	public Collection<GrantedAuthority> convert(Jwt jwt) {
		Object rolesClaim = jwt.getClaims().get("roles");
		if (!(rolesClaim instanceof Collection<?> roles)
				|| roles.stream().anyMatch(role -> !(role instanceof String))) {
			return List.of();
		}

		Set<GrantedAuthority> authorities = new LinkedHashSet<>();
		for (Object role : roles) {
			String authority = switch ((String) role) {
				case "ADMIN" -> "ROLE_ADMIN";
				case "READER" -> "ROLE_READER";
				default -> null;
			};
			if (authority != null) {
				authorities.add(new SimpleGrantedAuthority(authority));
			}
		}
		return new ArrayList<>(authorities);
	}
}
