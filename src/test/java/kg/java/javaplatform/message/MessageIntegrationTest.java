package kg.java.javaplatform.message;

import kg.java.javaplatform.user.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.*;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Pattern;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT, properties={
    "spring.datasource.url=jdbc:h2:mem:chat_tests;MODE=MSSQLServer;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver", "spring.datasource.username=sa",
    "spring.datasource.password=", "spring.jpa.hibernate.ddl-auto=create-drop"
})
class MessageIntegrationTest {
    @Autowired MessageService service;
    @Autowired MessageRepository messages;
    @Autowired UserRepository users;
    @Autowired PasswordEncoder encoder;
    @Value("${local.server.port}") int port;
    AppUser company, volunteer, stranger;
    @BeforeEach void prepare() {
        messages.deleteAll(); users.deleteAll();
        company=users.save(new AppUser("Компания Тест", "company@test.invalid",encoder.encode("Test-only-Password1!"),Role.ORGANIZATION,"Бишкек",""));
        volunteer=users.save(new AppUser("Волонтёр Тест", "volunteer@test.invalid",encoder.encode("Test-only-Password1!"),Role.VOLUNTEER,"Ош",""));
        stranger=users.save(new AppUser("Студент Тест", "student@test.invalid",encoder.encode("Test-only-Password1!"),Role.INTERNSHIP_STUDENT,"", ""));
    }
    @Test void allRolesCanExchangePersistentUnicodeMessages() {
        for(Role role:Role.values()) {
            AppUser person=users.save(new AppUser("Участник "+role, role+"@test.invalid",encoder.encode("Test-only-Password1!"),role,"", ""));
            var sent=service.send(person.getEmail(),company.getId(),"  Салам! Привет 👋  ");
            assertEquals("Салам! Привет 👋",messages.findById(sent.id()).orElseThrow().getBody());
            assertEquals(person.getId(),sent.senderId());
            service.send(company.getEmail(),person.getId(),"Здравствуйте!");
            assertEquals(2,service.history(person.getEmail(),company.getId(),null,null).messages().size());
        }
        assertEquals(5,service.conversations(company.getEmail(),0).size());
    }
    @Test void outsidersCannotReadOrMarkOtherPeoplesMessages() {
        var sent=service.send(company.getEmail(),volunteer.getId(),"Личное сообщение");
        assertTrue(service.history(stranger.getEmail(),company.getId(),null,null).messages().isEmpty());
        assertTrue(service.history(stranger.getEmail(),volunteer.getId(),null,null).messages().isEmpty());
        assertTrue(service.conversations(stranger.getEmail(),0).isEmpty());
        service.markRead(stranger.getEmail(),company.getId(),sent.id());
        assertNull(messages.findById(sent.id()).orElseThrow().getReadAt());
        assertEquals(1,service.unread(volunteer.getEmail()));
        service.markRead(volunteer.getEmail(),company.getId(),sent.id());
        assertEquals(0,service.unread(volunteer.getEmail()));
        assertEquals(sent.id(),service.history(company.getEmail(),volunteer.getId(),null,null).readThrough());
    }
    @Test void validatesRecipientsAndMessageSize() {
        for(String text:Arrays.asList(null,"", "   ","x".repeat(2001)))
            assertThrows(ResponseStatusException.class,()->service.send(company.getEmail(),volunteer.getId(),text));
        assertThrows(ResponseStatusException.class,()->service.send(company.getEmail(),company.getId(),"Hi"));
        assertThrows(ResponseStatusException.class,()->service.send(company.getEmail(),Long.MAX_VALUE,"Hi"));
        service.send(company.getEmail(),volunteer.getId(),"x".repeat(2000));
        assertEquals(1,messages.count());
    }
    @Test void historyIsPagedWithoutLosingMessages() {
        for(int i=0;i<55;i++)service.send(company.getEmail(),volunteer.getId(),"Сообщение "+i);
        var last=service.history(volunteer.getEmail(),company.getId(),null,null).messages();
        assertEquals(50,last.size()); assertEquals("Сообщение 5",last.getFirst().body());
        var first=service.history(volunteer.getEmail(),company.getId(),last.getFirst().id(),null).messages();
        assertEquals(5,first.size()); assertEquals("Сообщение 0",first.getFirst().body());
        assertEquals(5,service.history(volunteer.getEmail(),company.getId(),null,last.get(44).id()).messages().size());
        service.markRead(volunteer.getEmail(),company.getId(),last.getLast().id());
        service.send(company.getEmail(),volunteer.getId(),"Новое");
        assertEquals(1,service.unread(volunteer.getEmail()));
    }
    HttpClient client(){return HttpClient.newBuilder().cookieHandler(new CookieManager(null,CookiePolicy.ACCEPT_ALL)).build();}
    HttpResponse<String> get(HttpClient client,String path)throws Exception{return client.send(HttpRequest.newBuilder(URI.create("http://localhost:"+port+path)).GET().build(),HttpResponse.BodyHandlers.ofString());}
    String csrf(String html) {
        var matcher=Pattern.compile("name=\"_csrf\"[^>]*?(?:value|content)=\"([^\"]+)\"").matcher(html);
        assertTrue(matcher.find(),"Expected CSRF token in rendered HTML"); return matcher.group(1);
    }
    HttpClient login(String email)throws Exception {
        var client=client();String token=csrf(get(client,"/login").body());
        String form="email="+URLEncoder.encode(email,StandardCharsets.UTF_8)+"&password=Test-only-Password1%21&_csrf="+URLEncoder.encode(token,StandardCharsets.UTF_8);
        var response=client.send(HttpRequest.newBuilder(URI.create("http://localhost:"+port+"/login")).header("Content-Type","application/x-www-form-urlencoded").POST(HttpRequest.BodyPublishers.ofString(form)).build(),HttpResponse.BodyHandlers.ofString());
        assertEquals(302,response.statusCode());assertTrue(response.headers().firstValue("location").orElse("").endsWith("/dashboard"));return client;
    }
    @Test void realHttpSessionRequiresLoginAndCsrfAndDoesNotExposePrivateFields()throws Exception {
        assertEquals(302,get(client(),"/messages").statusCode());
        var c=login(company.getEmail()); var v=login(volunteer.getEmail()); var s=login(stranger.getEmail());
        var page=get(c,"/messages");assertEquals(200,page.statusCode());assertTrue(page.body().contains("Ваши диалоги"));
        String path="http://localhost:"+port+"/api/messages/with/"+volunteer.getId();
        String body="{\"body\":\"Тест <script>alert(1)</script>\",\"senderId\":"+stranger.getId()+"}";
        var denied=c.send(HttpRequest.newBuilder(URI.create(path)).header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(body)).build(),HttpResponse.BodyHandlers.ofString());
        assertEquals(403,denied.statusCode());
        var sent=c.send(HttpRequest.newBuilder(URI.create(path)).header("Content-Type","application/json").header("X-CSRF-TOKEN",csrf(page.body())).POST(HttpRequest.BodyPublishers.ofString(body)).build(),HttpResponse.BodyHandlers.ofString());
        assertEquals(200,sent.statusCode());assertTrue(sent.body().contains("\"senderId\":"+company.getId()));
        assertTrue(get(v,"/api/messages/with/"+company.getId()).body().contains("alert(1)"));
        assertFalse(get(s,"/api/messages/with/"+company.getId()).body().contains("alert(1)"));
        var people=get(c,"/api/messages/people");assertFalse(people.body().contains("passwordHash"));assertFalse(people.body().contains("@test.invalid"));
        assertTrue(people.headers().firstValue("Cache-Control").orElse("").contains("no-store"));
    }
}
