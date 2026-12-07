package com.oudluxe.order.infrastructure;

import java.math.BigDecimal;

record FrankfurterRate(String date, String base, String quote, BigDecimal rate) {
}
