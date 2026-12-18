package com.wilkom.citymanagementapi.security;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.security.interfaces.RSAPublicKey;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.converter.RsaKeyConverters;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.util.Assert;

@Configuration
@EnableWebSecurity
public class SecurityConfiguration {

	@Bean
	Clock securityClock() {
		return Clock.systemUTC();
	}

	@Bean
	JwtDecoder jwtDecoder(
			@Value("${security.jwt.public-key}") String publicKey,
			@Value("${security.jwt.issuer}") String issuer,
			@Value("${security.jwt.audience}") String audience,
			Clock securityClock) {
		Assert.hasText(publicKey, "security.jwt.public-key must be configured");
		Assert.hasText(issuer, "security.jwt.issuer must be configured");
		Assert.hasText(audience, "security.jwt.audience must be configured");
		RSAPublicKey rsaPublicKey = RsaKeyConverters.x509().convert(
				new ByteArrayInputStream(publicKey.getBytes(StandardCharsets.UTF_8)));
		NimbusJwtDecoder decoder = NimbusJwtDecoder.withPublicKey(rsaPublicKey)
				.signatureAlgorithm(SignatureAlgorithm.RS256)
				.build();
		JwtTimestampValidator timestampValidator = new JwtTimestampValidator(Duration.ofSeconds(60));
		timestampValidator.setClock(securityClock);
		OAuth2TokenValidator<Jwt> expirationValidator = jwt -> jwt.getExpiresAt() == null
				? invalidToken()
				: OAuth2TokenValidatorResult.success();
		OAuth2TokenValidator<Jwt> audienceValidator = jwt -> jwt.getAudience() != null
				&& jwt.getAudience().contains(audience)
				? OAuth2TokenValidatorResult.success()
				: invalidToken();
		decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
				List.of(
						new JwtIssuerValidator(issuer),
						timestampValidator,
						expirationValidator,
						audienceValidator)));
		return decoder;
	}

	@Bean
	JwtRoleConverter jwtRoleConverter() {
		return new JwtRoleConverter();
	}

	@Bean
	JwtAuthenticationConverter jwtAuthenticationConverter(JwtRoleConverter roleConverter) {
		JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
		converter.setJwtGrantedAuthoritiesConverter(roleConverter);
		return converter;
	}

	@Bean
	SecurityFilterChain securityFilterChain(
			HttpSecurity http,
			JwtDecoder jwtDecoder,
			JwtAuthenticationConverter jwtAuthenticationConverter,
			ApiSecurityHandlers handlers) throws Exception {
		http
				.csrf(AbstractHttpConfigurer::disable)
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.authorizeHttpRequests(authorize -> authorize
						.requestMatchers(HttpMethod.POST, "/api/v1/municipalities").hasRole("ADMIN")
						.requestMatchers(HttpMethod.GET, "/api/v1/municipalities/by-code/*")
						.hasAnyRole("ADMIN", "READER")
						.requestMatchers(HttpMethod.GET, "/api/v1/municipalities/*")
						.hasAnyRole("ADMIN", "READER")
						.anyRequest().denyAll())
				.exceptionHandling(exceptions -> exceptions
						.authenticationEntryPoint(handlers)
						.accessDeniedHandler(handlers))
				.oauth2ResourceServer(resourceServer -> resourceServer
						.jwt(jwt -> jwt
								.decoder(jwtDecoder)
								.jwtAuthenticationConverter(jwtAuthenticationConverter))
						.authenticationEntryPoint(handlers)
						.accessDeniedHandler(handlers));
		return http.build();
	}

	private static OAuth2TokenValidatorResult invalidToken() {
		return OAuth2TokenValidatorResult.failure(
				new OAuth2Error("invalid_token", "The token is invalid.", null));
	}
}
