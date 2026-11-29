package com.labslot.config;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * One clock for the whole app, in the college's time zone. Services ask this clock for "now"
 * instead of calling LocalDateTime.now(), so tests can pin the time.
 */
@Configuration
public class TimeConfig {

    @Bean
    Clock clock(@Value("${labslot.time-zone}") String timeZone) {
        return Clock.system(ZoneId.of(timeZone));
    }
}
