package com.example.MehdiDemoApplication.service;

import com.example.MehdiDemoApplication.model.DesignOption;
import com.example.MehdiDemoApplication.model.DesignOptionType;
import com.example.MehdiDemoApplication.repository.DesignOptionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DesignOptionsServiceTest {

    @Mock
    private DesignOptionRepository designOptionRepository;

    @InjectMocks
    private DesignOptionsService designOptionsService;

    @Test
    void getOptions_shouldUseRepositoryValues_whenConfiguredOptionsExist() {
        when(designOptionRepository.findByOptionTypeAndActiveTrueOrderByDisplayOrderAscOptionValueAsc(DesignOptionType.STYLE))
                .thenReturn(List.of(option(DesignOptionType.STYLE, "Arabic"), option(DesignOptionType.STYLE, "Bridal")));
        when(designOptionRepository.findByOptionTypeAndActiveTrueOrderByDisplayOrderAscOptionValueAsc(DesignOptionType.AREA))
                .thenReturn(List.of(option(DesignOptionType.AREA, "Back Hand")));
        when(designOptionRepository.findByOptionTypeAndActiveTrueOrderByDisplayOrderAscOptionValueAsc(DesignOptionType.COMPLEXITY))
                .thenReturn(List.of(option(DesignOptionType.COMPLEXITY, "Medium")));

        Map<String, List<String>> options = designOptionsService.getOptions();

        assertEquals(List.of("Arabic", "Bridal"), options.get("styles"));
        assertEquals(List.of("Back Hand"), options.get("areas"));
        assertEquals(List.of("Medium"), options.get("complexities"));
    }

    @Test
    void getOptions_shouldFallBackToDefaults_whenRepositoryReturnsEmptyLists() {
        when(designOptionRepository.findByOptionTypeAndActiveTrueOrderByDisplayOrderAscOptionValueAsc(DesignOptionType.STYLE))
                .thenReturn(List.of());
        when(designOptionRepository.findByOptionTypeAndActiveTrueOrderByDisplayOrderAscOptionValueAsc(DesignOptionType.AREA))
                .thenReturn(List.of());
        when(designOptionRepository.findByOptionTypeAndActiveTrueOrderByDisplayOrderAscOptionValueAsc(DesignOptionType.COMPLEXITY))
                .thenReturn(List.of());

        Map<String, List<String>> options = designOptionsService.getOptions();

        assertEquals(List.of("Floral", "Arabic", "Bridal", "Minimalist", "Traditional", "Custom"), options.get("styles"));
        assertEquals(List.of("Full Hands", "Half Hands", "Back Hand", "Feet"), options.get("areas"));
        assertEquals(List.of("Simple", "Medium", "Heavy"), options.get("complexities"));
    }

    private DesignOption option(DesignOptionType type, String value) {
        DesignOption option = new DesignOption();
        option.setOptionType(type);
        option.setOptionValue(value);
        option.setActive(true);
        return option;
    }
}
