package com.example.taper.model.dto;

public record ApiResponseDTO<T>(
        String status,
        String message,
        T data
) {
    public static <T> ApiResponseDTO<T> success(T data, String message) {
        return new ApiResponseDTO<>("success", message, data);
    }

    public static <T> ApiResponseDTO<T> success(T data) {
        return new ApiResponseDTO<>("success", null, data);
    }

    public static <T> ApiResponseDTO<T> error(String message) {
        return new ApiResponseDTO<>("error", message, null);
    }
}
