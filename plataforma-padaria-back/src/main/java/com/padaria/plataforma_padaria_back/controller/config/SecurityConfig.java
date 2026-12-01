package com.padaria.plataforma_padaria_back.controller.config;

import com.padaria.plataforma_padaria_back.model.Funcionario;
import com.padaria.plataforma_padaria_back.repository.ClienteRepository;
import com.padaria.plataforma_padaria_back.repository.FuncionarioRepository;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
public class SecurityConfig {
    private final ClienteRepository clientes;
    private final FuncionarioRepository funcionarios;

    public SecurityConfig(ClienteRepository clientes, FuncionarioRepository funcionarios) {
        this.clientes = clientes;
        this.funcionarios = funcionarios;
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            Collection<GrantedAuthority> authorities = new ArrayList<>();
            Object claim = jwt.getClaim("userId");
            if (!(claim instanceof Number number)) return authorities;
            Long userId = number.longValue();
            String tokenRole = jwt.getClaimAsString("role");

            if ("CLIENTE".equals(tokenRole)) {
                clientes.findById(userId).filter(c -> Boolean.TRUE.equals(c.getAtivo()))
                    .ifPresent(c -> authorities.add(new SimpleGrantedAuthority("ROLE_CLIENTE")));
                return authorities;
            }

            if ("FUNCIONARIO".equals(tokenRole) || "ADMINISTRADOR".equals(tokenRole)) {
                funcionarios.findById(userId).filter(f -> Boolean.TRUE.equals(f.getAtivo())).ifPresent(funcionario -> {
                    authorities.add(new SimpleGrantedAuthority("ROLE_FUNCIONARIO"));
                    if (Boolean.TRUE.equals(funcionario.getAdministrador())) {
                        authorities.add(new SimpleGrantedAuthority("ROLE_ADMINISTRADOR"));
                    }
                });
            }
            return authorities;
        });

        http
            .cors(Customizer.withDefaults())
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .httpBasic(basic -> basic.disable())
            .formLogin(form -> form.disable())
            .logout(logout -> logout.disable())
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .requestMatchers("/api/status/**", "/api/auth/clientes", "/api/auth/login/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/produtos/**", "/api/categorias/**", "/api/turnos/**").permitAll()
                .requestMatchers("/api/admin/funcionarios/**").hasRole("ADMINISTRADOR")
                .requestMatchers("/api/admin/**").hasRole("FUNCIONARIO")
                .requestMatchers("/api/clientes/**").hasRole("CLIENTE")
                .requestMatchers("/api/funcionarios/**").hasRole("FUNCIONARIO")
                .requestMatchers("/api/pedidos/**").hasRole("CLIENTE")
                .anyRequest().authenticated()
            )
            .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(converter)));
        return http.build();
    }

    @Bean
    UserDetailsService noInMemoryUsers() {
        return username -> { throw new UsernameNotFoundException("A autenticação é feita exclusivamente por JWT."); };
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(@Value("${app.cors.allowed-origins:http://localhost:5173,http://127.0.0.1:5173}") String origins) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(Arrays.stream(origins.split(",")).map(String::trim).filter(s -> !s.isBlank()).toList());
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept"));
        config.setExposedHeaders(List.of("Authorization"));
        config.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
