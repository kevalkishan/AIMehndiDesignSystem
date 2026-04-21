package com.example.MehdiDemoApplication.service;

import com.example.MehdiDemoApplication.model.DesignOption;
import com.example.MehdiDemoApplication.model.DesignOptionType;
import com.example.MehdiDemoApplication.repository.DesignOptionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class DesignOptionsService {

    private static final Logger log = LoggerFactory.getLogger(DesignOptionsService.class);

    private final DesignOptionRepository designOptionRepository;

    public DesignOptionsService(DesignOptionRepository designOptionRepository) {
        this.designOptionRepository = designOptionRepository;
    }

    @Transactional(readOnly = true)
    public Map<String, List<String>> getOptions() {
        List<String> styles = readOptions(
                DesignOptionType.STYLE,
                List.of("Floral", "Arabic", "Bridal", "Minimalist", "Traditional", "Custom")
        );
        List<String> areas = readOptions(
                DesignOptionType.AREA,
                List.of("Full Hands", "Half Hands", "Back Hand", "Feet")
        );
        List<String> complexities = readOptions(
                DesignOptionType.COMPLEXITY,
                List.of("Simple", "Medium", "Heavy")
        );

        return Map.of(
                "styles", styles,
                "areas", areas,
                "complexities", complexities
        );
    }
//TODO use Cache
    private List<String> readOptions(DesignOptionType optionType, List<String> fallback) {
        List<String> configured = designOptionRepository
                .findByOptionTypeAndActiveTrueOrderByDisplayOrderAscOptionValueAsc(optionType)
                .stream()
                .map(DesignOption::getOptionValue)
                .toList();

        if (configured.isEmpty()) {
            log.debug("Using fallback design options for type={}", optionType);
            return fallback;
        }
        log.debug("Using configured design options for type={} count={}", optionType, configured.size());
        return configured;
    }
}
