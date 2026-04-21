package com.example.MehdiDemoApplication.Seeder;

import com.example.MehdiDemoApplication.model.DesignOption;
import com.example.MehdiDemoApplication.repository.DesignOptionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DesignOptionSeederTest {

    @Mock
    private DesignOptionRepository designOptionRepository;

    private DesignOptionSeeder designOptionSeeder;

    @BeforeEach
    void setUp() {
        designOptionSeeder = new DesignOptionSeeder(designOptionRepository);
    }

    @Test
    void seed_shouldCreateAllDefaultOptions_whenMissing() {
        when(designOptionRepository.findByOptionTypeAndOptionValueIgnoreCase(any(), anyString()))
                .thenReturn(java.util.Optional.empty());

        designOptionSeeder.seed();

        verify(designOptionRepository, times(13)).save(any(DesignOption.class));
    }

    @Test
    void seed_shouldBeIdempotent_whenOptionsAlreadyExist() {
        when(designOptionRepository.findByOptionTypeAndOptionValueIgnoreCase(any(), anyString()))
                .thenReturn(java.util.Optional.of(new DesignOption()));

        designOptionSeeder.seed();

        verify(designOptionRepository, never()).save(any(DesignOption.class));
    }

    @Test
    void seed_shouldCreateOnlyMissingOptions_whenPartiallySeeded() {
        when(designOptionRepository.findByOptionTypeAndOptionValueIgnoreCase(any(), anyString()))
                .thenAnswer(invocation -> {
                    String optionValue = invocation.getArgument(1);
                    if ("Floral".equalsIgnoreCase(optionValue)) {
                        return java.util.Optional.of(new DesignOption());
                    }
                    return java.util.Optional.empty();
                });

        designOptionSeeder.seed();

        verify(designOptionRepository, times(12)).save(any(DesignOption.class));
    }
}
