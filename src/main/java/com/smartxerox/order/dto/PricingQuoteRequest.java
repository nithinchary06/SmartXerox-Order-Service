package com.smartxerox.order.dto;

import com.smartxerox.order.enums.PaperSize;
import com.smartxerox.order.enums.PrintSides;
import java.util.UUID;
public record PricingQuoteRequest(UUID shopId, int pageCount, int copies, Integer selectedPageCount,
                                 PaperSize paperSize, PrintSides sides, boolean color) {}
