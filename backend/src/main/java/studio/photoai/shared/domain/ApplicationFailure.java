package studio.photoai.shared.domain;

public final class ApplicationFailure extends RuntimeException {
    private final int status;
    public ApplicationFailure(int status,String message) { super(message); this.status=status; }
    public int status() { return status; }
    public static ApplicationFailure notFound() {return new ApplicationFailure(404,"Resource not found");}
    public static ApplicationFailure stale() {return new ApplicationFailure(412,"Revision changed; reload the resource");}
}

