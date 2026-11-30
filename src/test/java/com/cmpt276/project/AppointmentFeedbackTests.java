package com.cmpt276.project;

import com.cmpt276.project.model.Account;
import com.cmpt276.project.model.Appointment;
import com.cmpt276.project.model.AppointmentFeedback;
import com.cmpt276.project.model.RoleType;
import com.cmpt276.project.owner.model.Salon;
import com.cmpt276.project.owner.model.SalonService;
import com.cmpt276.project.owner.store.SalonStore;
import com.cmpt276.project.repository.AccountRepository;
import com.cmpt276.project.repository.AppointmentFeedbackRepository;
import com.cmpt276.project.repository.AppointmentRepository;
import com.cmpt276.project.service.AppointmentFeedbackService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:appointment-feedback;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false",
        "bookeasy.email.enabled=false",
        "bookeasy.sms.enabled=false"
})
@AutoConfigureMockMvc
class AppointmentFeedbackTests {
    private static final String ALEX = "alex@example.invalid";
    private static final String SAM = "sam@example.invalid";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private AppointmentFeedbackRepository feedbackRepository;

    @Autowired
    private SalonStore salonStore;

    @Test
    void sendsFeedbackOnlyOnce() throws Exception {
        Account alex = accountRepository.save(new Account("Alex Lee", ALEX, "fake-password-hash", RoleType.CUSTOMER));

        saveSalon();

        Appointment appointment = appointmentRepository.save(new Appointment(
                "Haircut", "feedback-service", "feedback-salon", LocalDate.now().minusDays(2), "10:00", alex));

        MvcResult first = sendFeedback(appointment);
        MvcResult second = sendFeedback(appointment);

        assertEquals("Your feedback was sent to CS_Salon.", first.getFlashMap().get("message"));
        assertEquals("You already sent feedback for this appointment.", second.getFlashMap().get("errorMessage"));
        List<AppointmentFeedback> saved = feedbackRepository.findAll();
        assertEquals(1, saved.size());
        assertEquals(5, saved.get(0).getRating());
        assertEquals("Great cut", saved.get(0).getComment());

        String page = mockMvc.perform(get("/customer/appointments/feedback")
                .param("id", String.valueOf(appointment.getId()))
                .with(user(ALEX).roles("CUSTOMER")))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertTrue(page.contains("You already sent feedback for this appointment."), page);
        assertFalse(page.contains("Send feedback"));
    }

    @Test
    void showsFeedbackButtonOnlyForFinishedAppointments() throws Exception {
        Account sam = accountRepository.save(new Account("Sam Park", SAM, "fake-password-hash", RoleType.CUSTOMER));
        saveSalon();

        Appointment past = appointmentRepository.save(new Appointment(
                "Haircut", "feedback-service", "feedback-salon", LocalDate.now().minusDays(2), "10:00", sam));
        Appointment future = appointmentRepository.save(new Appointment(
                "Haircut", "feedback-service", "feedback-salon", LocalDate.now().plusDays(2), "10:00", sam));

        String page = mockMvc.perform(get("/customer/appointments")
                .with(user(SAM).roles("CUSTOMER")))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertTrue(page.contains("/customer/appointments/feedback?id=" + past.getId() + "\""), page);
        assertFalse(page.contains("/customer/appointments/feedback?id=" + future.getId() + "\""));
    }

    @Test
    void cannotMoveAFinishedAppointment() throws Exception {
        Account jamie = accountRepository.save(new Account(
                "Jamie Chen", "jamie@example.invalid", "fake-password-hash", RoleType.CUSTOMER));
        LocalDate visitDate = LocalDate.now().minusDays(2);
        Appointment appointment = appointmentRepository.save(new Appointment(
                "Haircut", "feedback-service", "feedback-salon", visitDate, "10:00", jamie));

        MvcResult result = mockMvc.perform(post("/customer/appointments/edit")
                .param("id", String.valueOf(appointment.getId()))
                .param("appointmentDate", LocalDate.now().plusDays(3).toString())
                .param("appointmentTime", "10:00")
                .with(user("jamie@example.invalid").roles("CUSTOMER")).with(csrf()))
                .andExpect(status().is3xxRedirection()).andReturn();

        assertEquals("This appointment is already over, so it can't be moved.",
                result.getFlashMap().get("errorMessage"));
        Appointment saved = appointmentRepository.findById(appointment.getId()).get();
        assertEquals(visitDate, saved.getAppointmentDate());
        assertEquals("10:00", saved.getAppointmentTime());
    }

    @Test
    void ownerSeesOnlyTheirSalonFeedback() throws Exception {
        Account owner = accountRepository.save(new Account(
                "Jo Owner", "feedback-owner@example.invalid", "fake-password-hash", RoleType.SALONOWNER));
        Account kim = accountRepository.save(new Account(
                "Kim Diaz", "kim@example.invalid", "fake-password-hash", RoleType.CUSTOMER));

        Salon salon = new Salon();
        salon.setId("owner-feedback-salon");
        salon.setOwnerId(String.valueOf(owner.getId()));
        salon.setSlug("owner-feedback-salon");
        salon.setName("Kim's Salon");
        salon.setAddress("456 Oak Street");
        salonStore.save(salon);

        Appointment ownSalonVisit = appointmentRepository.save(new Appointment(
                "Colour", "colour-service", "owner-feedback-salon", LocalDate.now().minusDays(3), "11:00", kim));
        Appointment otherSalonVisit = appointmentRepository.save(new Appointment(
                "Shave", "shave-service", "other-feedback-salon", LocalDate.now().minusDays(3), "12:00", kim));
        AppointmentFeedback own = feedbackRepository.save(new AppointmentFeedback(ownSalonVisit, 4, "Nice colour"));
        AppointmentFeedback other = feedbackRepository.save(new AppointmentFeedback(otherSalonVisit, 2, "Too rushed"));

        String page = mockMvc.perform(get("/owner/feedback")
                .with(user("feedback-owner@example.invalid").roles("SALONOWNER")))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertTrue(page.contains("Nice colour"), page);
        assertTrue(page.contains("Average rating 4.0 out of 5 from 1 response"), page);
        assertTrue(page.contains("Kim Diaz"));
        assertFalse(page.contains("Too rushed"));

        // sendsFeedbackOnlyOnce counts every saved feedback row
        feedbackRepository.deleteAll(List.of(own, other));
    }

    @Test
    void doubleSubmitShowsAlreadySent() {
        AppointmentFeedbackRepository repository = mock(AppointmentFeedbackRepository.class);
        AppointmentFeedbackService service = new AppointmentFeedbackService(repository);
        Appointment appointment = new Appointment(
                "Haircut", "feedback-service", "feedback-salon", LocalDate.now().minusDays(3), "10:00", null);
        when(repository.existsByAppointmentId(anyInt())).thenReturn(false);
        when(repository.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("duplicate appointment"));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.saveFeedback(appointment, 5, "Great cut"));

        assertEquals("You already sent feedback for this appointment.", error.getMessage());
    }

    private void saveSalon() {
        Salon salon = new Salon();
        salon.setId("feedback-salon");
        salon.setOwnerId("feedback-owner");
        salon.setSlug("feedback-salon");
        salon.setName("CS_Salon");
        salon.setAddress("123 Main Street");
        SalonService service = new SalonService();
        service.setId("feedback-service");
        service.setName("Haircut");
        service.setPrice(new BigDecimal("25.00"));
        salon.getServices().add(service);
        salonStore.save(salon);
    }

    private MvcResult sendFeedback(Appointment appointment) throws Exception {
        return mockMvc.perform(post("/customer/appointments/feedback")
                .param("id", String.valueOf(appointment.getId()))
                .param("rating", "5").param("comment", "Great cut")
                .with(user(ALEX).roles("CUSTOMER")).with(csrf()))
                .andExpect(status().is3xxRedirection()).andReturn();
    }
}
