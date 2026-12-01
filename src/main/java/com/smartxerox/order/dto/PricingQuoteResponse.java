package com.smartxerox.order.dto;

import com.smartxerox.order.enums.PaperSize;
import com.smartxerox.order.enums.PrintSides;
import java.math.BigDecimal;
import java.util.UUID;
public record PricingQuoteResponse(UUID shopId, String currency, int documentPageCount,
                                  int selectedPageCount, int copies, int impressions, int sheets,
                                  boolean color, PaperSize paperSize, PrintSides sides,
                                  BigDecimal printingCharge, BigDecimal paperCharge,
                                  BigDecimal subtotal, BigDecimal taxPercent, BigDecimal taxAmount,
                                  BigDecimal total) {}
