package edu.ysu.officeque.security;

import java.time.Clock;
import java.time.ZoneId;
import edu.ysu.officeque.policy.LoginAttemptTracker;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class AppConfig {
    @Bean
    public Clock applicationClock(@Value("${officeque.zone:America/New_York}") String zone) {
        return Clock.system(ZoneId.of(zone));
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public LoginAttemptTracker loginAttemptTracker(Clock clock) {
        return new LoginAttemptTracker(clock);
    }
}
