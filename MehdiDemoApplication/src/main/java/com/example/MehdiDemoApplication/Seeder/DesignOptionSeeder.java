package com.example.MehdiDemoApplication.Seeder;

import com.example.MehdiDemoApplication.model.DesignOption;
import com.example.MehdiDemoApplication.model.DesignOptionType;
import com.example.MehdiDemoApplication.repository.DesignOptionRepository;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DesignOptionSeeder {

    private final DesignOptionRepository designOptionRepository;

    public DesignOptionSeeder(DesignOptionRepository designOptionRepository) {
        this.designOptionRepository = designOptionRepository;
    }

    public void seed() {
        seedOptions(DesignOptionType.STYLE, List.of(
                "Floral",
                "Arabic",
                "Bridal",
                "Minimalist",
                "Traditional",
                "Custom"
        ));

        seedOptions(DesignOptionType.AREA, List.of(
                "Full Hands",
                "Half Hands",
                "Back Hand",
                "Feet"
        ));

        seedOptions(DesignOptionType.COMPLEXITY, List.of(
                "Simple",
                "Medium",
                "Heavy"
        ));
    }

    private void seedOptions(DesignOptionType type, List<String> values) {
        for (int i = 0; i < values.size(); i++) {
            createDesignOptionIfMissing(type, values.get(i), i + 1);
        }
    }

    private void createDesignOptionIfMissing(DesignOptionType optionType, String optionValue, int displayOrder) {
        if (designOptionRepository.findByOptionTypeAndOptionValueIgnoreCase(optionType, optionValue).isPresent()) {
            return;
        }

        DesignOption option = new DesignOption();
        option.setOptionType(optionType);
        option.setOptionValue(optionValue);
        option.setDisplayOrder(displayOrder);
        option.setActive(true);
        designOptionRepository.save(option);
    }
}
