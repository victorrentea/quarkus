package victor.training.quarkus.i_panache;

import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

import java.util.List;

/**
 * ZIUA 2: CRUD-ul minim peste o entitate Panache.
 * <pre>
 *   curl localhost:8085/api/users
 *   curl localhost:8085/api/users/gmail
 *   curl "localhost:8085/api/users/by-domain?domain=@yahoo.com"
 *   curl -X POST localhost:8085/api/users -H 'Content-Type: application/json' \
 *        -d '{"name":"Dan","email":"dan@gmail.com"}'
 * </pre>
 * ⚠️ Aici intorc <b>entitatea</b> direct, ca sa ramana exemplul mic. Regula de ziua 1 nu s-a
 * schimbat: in productie intorci un DTO (vezi {@code e_rest/TrainingDto}), altfel serializezi
 * proxy-uri lazy si legi contractul REST de schema bazei.
 */
@Path("/api/users")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class UserResource {

  @Inject
  UserService userService;

  @GET
  public List<User> getAllUsers() {
    return userService.getAllUsers();
  }

  /** Exact metoda ceruta: apel static pe clasa entitate, prin serviciu. */
  @GET
  @Path("/gmail")
  public List<User> getGmailUsers() {
    return userService.getGmailUsers();
  }

  @GET
  @Path("/by-domain")
  public List<User> getByDomain(@QueryParam("domain") String domain) {
    return User.findByEmailDomain(domain);
  }

  @POST
  public User register(User user) {
    return userService.register(user.name, user.email);
  }

  @PUT
  @Path("/{id}/name")
  public void rename(@PathParam("id") Long id, String newName) {
    userService.rename(id, newName);
  }

  @DELETE
  @Path("/{id}")
  public boolean deleteUser(@PathParam("id") Long id) {
    return userService.deleteUser(id);
  }
}
