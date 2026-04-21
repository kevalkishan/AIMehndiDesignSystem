package com.example.MehdiDemoApplication.repository;

import com.example.MehdiDemoApplication.model.DesignOption;
import com.example.MehdiDemoApplication.model.DesignOptionType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DesignOptionRepository extends JpaRepository<DesignOption, Long> {
    List<DesignOption> findByOptionTypeAndActiveTrueOrderByDisplayOrderAscOptionValueAsc(DesignOptionType optionType);

    Optional<DesignOption> findByOptionTypeAndOptionValueIgnoreCase(DesignOptionType optionType, String optionValue);
}
