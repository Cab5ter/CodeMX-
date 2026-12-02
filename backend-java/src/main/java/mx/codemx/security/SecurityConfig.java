package mx.codemx.security;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private static final String[] RUTAS_PUBLICAS = {
            "/auth/login",
            "/auth/firebase",
            "/v3/**",
            "/swagger",
            "/swagger/**",
            "/swagger-ui.html",
            "/swagger-ui/**",
            "/error",
            "/api/hub/**",
            "/actuator/health",
    };

    private static final String[] RECURSOS_FLUTTER = {
            "/", "/index.html", "/manifest.json", "/favicon.png",
            "/flutter.js", "/flutter_bootstrap.js", "/flutter_service_worker.js",
            "/main.dart.js", "/version.json", "/assets/**", "/canvaskit/**", "/icons/**",
    };

    @Bean
    SecurityFilterChain cadenaDeFiltros(
            HttpSecurity http, JwtFilter jwtFilter,
            @Value("${codemx.flutter-only:false}") boolean soloFlutter) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .sessionManagement(sesion -> sesion.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(rutas -> {
                    if (soloFlutter) {
                        rutas.requestMatchers(
                                "/auth/login", "/api/usuarios", "/api/usuarios/**",
                                "/api/duelos/**", "/api/hub/**",
                                "/v3/**", "/swagger", "/swagger/**", "/swagger-ui.html", "/swagger-ui/**")
                                .denyAll();
                        rutas.requestMatchers(HttpMethod.GET, "/api/envios/**").denyAll();
                    }
                    rutas.requestMatchers(RUTAS_PUBLICAS).permitAll()
                            .requestMatchers(HttpMethod.GET, RECURSOS_FLUTTER).permitAll()
                            .requestMatchers(HttpMethod.HEAD, RECURSOS_FLUTTER).permitAll()
                            .requestMatchers(HttpMethod.POST, "/api/usuarios").permitAll()
                            .requestMatchers(HttpMethod.POST, "/api/usuarios/login").permitAll()
                            .anyRequest().authenticated();
                })
                .exceptionHandling(errores -> errores
                        .authenticationEntryPoint((peticion, respuesta, excepcion) ->
                                responder(respuesta, HttpServletResponse.SC_UNAUTHORIZED,
                                        "Falta el token o ya no es válido. Inicia sesión en POST /auth/login "
                                                + "y manda el encabezado 'Authorization: Bearer <token>'."))
                        .accessDeniedHandler((peticion, respuesta, excepcion) ->
                                respuesta.sendError(HttpServletResponse.SC_FORBIDDEN)))
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    private static void responder(HttpServletResponse respuesta, int estado, String mensaje)
            throws java.io.IOException {
        respuesta.setStatus(estado);
        respuesta.setContentType(MediaType.APPLICATION_JSON_VALUE);
        respuesta.setCharacterEncoding("UTF-8");
        respuesta.getWriter().write("{\"error\":\"" + mensaje + "\"}");
    }
}
