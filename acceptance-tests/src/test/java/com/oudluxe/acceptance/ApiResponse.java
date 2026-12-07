package com.oudluxe.acceptance;

import tools.jackson.databind.JsonNode;

record ApiResponse(int status, JsonNode body) {
}
