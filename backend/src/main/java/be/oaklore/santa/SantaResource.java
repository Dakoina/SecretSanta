package be.oaklore.santa;

import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.io.UncheckedIOException;
import java.util.Map;
import java.util.function.Supplier;

@Path("/api")
@Produces(MediaType.APPLICATION_JSON)
public class SantaResource {
    public record Update(String wishes) {}
    private final Exchange exchange;
    private final String adminKey;

    SantaResource(Exchange exchange, @ConfigProperty(name="santa.admin-key") String key) {
        if (key.isBlank() || key.length() < 32) throw new IllegalStateException("Stel een lange willekeurige beheersleutel in.");
        this.exchange = exchange;
        this.adminKey = key;
    }

    @GET @Path("/admin")
    public Response status(@HeaderParam("Authorization") String auth) {
        return admin(auth, exchange::status);
    }

    @POST @Path("/admin") @Consumes(MediaType.APPLICATION_JSON)
    public Response start(@HeaderParam("Authorization") String auth, @HeaderParam("X-Draw-Version") long version,
                          Draw.Request request) {
        return admin(auth, () -> exchange.start(request, version));
    }

    @POST @Path("/admin/resend/{index}")
    public Response resend(@HeaderParam("Authorization") String auth, @HeaderParam("X-Draw-Version") long version,
                           @PathParam("index") int index) {
        return admin(auth, () -> exchange.resend(index, version));
    }

    @DELETE @Path("/admin")
    public Response close(@HeaderParam("Authorization") String auth, @HeaderParam("X-Draw-Version") long version) {
        return admin(auth, () -> exchange.close(version));
    }

    @GET @Path("/ticket")
    public Response open(@HeaderParam("Authorization") String auth) {
        return respond(() -> exchange.ticket(key(auth), null));
    }

    @PUT @Path("/ticket") @Consumes(MediaType.APPLICATION_JSON)
    public Response save(@HeaderParam("Authorization") String auth, Update body) {
        if (body == null || body.wishes() == null) return error(400, "De wensen ontbreken.");
        return respond(() -> exchange.ticket(key(auth), body.wishes()));
    }

    private String key(String auth) {
        return auth != null && auth.startsWith("Bearer ") ? auth.substring(7) : "";
    }

    private Response admin(String auth, Supplier<Exchange.Status> action) {
        if (!Access.matches(key(auth), adminKey)) return error(401, "Ongeldige beheersleutel.");
        return respond(action);
    }

    private Response respond(Supplier<?> action) {
        try {
            return Response.ok(action.get()).build();
        } catch (SecurityException invalid) {
            return error(401, "Deze link is ongeldig of verlopen.");
        } catch (IllegalArgumentException invalid) {
            return error(400, invalid.getMessage());
        } catch (IllegalStateException conflict) {
            return error(409, conflict.getMessage());
        } catch (UncheckedIOException failure) {
            return error(503, "De trekking is tijdelijk niet beschikbaar. Controleer de opslag.");
        }
    }

    private Response error(int status, String message) {
        return Response.status(status).entity(Map.of("message", message)).build();
    }
}
