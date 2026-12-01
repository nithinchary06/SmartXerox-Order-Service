package com.smartxerox.order.dto;

import com.smartxerox.order.enums.PaperSize;
import com.smartxerox.order.enums.PrintSides;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.util.UUID;

public record CreateOrderRequest(
        @NotNull UUID shopId,
        @NotNull UUID documentId,
        @Min(1) Integer selectedPageCount,
        @Min(1) @Max(1000) int copies,
        @NotNull PaperSize paperSize,
        @NotNull PrintSides sides,
        boolean color,
        @Pattern(regexp = "^$|^\\+?[0-9]{10,15}$") String customerPhone
) {}
