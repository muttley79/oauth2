package com.cal.oauth2.dto.response;

import java.util.List;
import java.util.Map;

public record JwksResponse(List<Map<String, Object>> keys) {}
