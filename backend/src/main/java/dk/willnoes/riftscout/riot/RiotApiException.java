package dk.willnoes.riftscout.riot;

public class RiotApiException extends RuntimeException {
    private final int status;

    public RiotApiException(int status, String message) {
        super(message);
        this.status = status;
    }

    public int status() {
        return status;
    }

    public boolean isNotFound() {
        return status == 404;
    }

    public boolean isAuthProblem() {
        return status == 401 || status == 403;
    }
}
