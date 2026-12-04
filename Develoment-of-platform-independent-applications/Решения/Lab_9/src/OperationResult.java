public record OperationResult(boolean isSuccess, String message) {
    public static OperationResult Ok(String message) {
        return new OperationResult(true, message);
    }

    public static OperationResult Fail(String message) {
        return new OperationResult(false, message);
    }
}
