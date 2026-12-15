package com.mypropertyfact.estate.dtos;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** One project created today, for the admin dashboard "Today's listings" card. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AdminTodayProjectDto {
    private int id;
    private String projectName;
    private String slugURL;
    private String builderName;
    private String cityName;
    /** projects.status: true = live on the website, false = draft. */
    private boolean published;
    private LocalDateTime createdAt;
    /** True when the project was created by the Claude property-import automation. */
    private boolean automation;

    public AdminTodayProjectDto(int id, String projectName, String slugURL, String builderName,
                                String cityName, boolean published, LocalDateTime createdAt) {
        this(id, projectName, slugURL, builderName, cityName, published, createdAt, false);
    }
}
