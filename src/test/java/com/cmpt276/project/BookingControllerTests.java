package com.cmpt276.project;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.session.FindByIndexNameSessionRepository;

import com.cmpt276.project.model.Account;
import com.cmpt276.project.model.Appointment;
import com.cmpt276.project.model.RoleType;
import com.cmpt276.project.owner.model.OpeningDay;
import com.cmpt276.project.owner.model.Salon;
import com.cmpt276.project.owner.model.SalonService;
import com.cmpt276.project.owner.service.OwnerService;
import com.cmpt276.project.service.BookingService;


@SpringBootTest
@AutoConfigureMockMvc
class BookingControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private FindByIndexNameSessionRepository<?> sessionRepository;

    @MockitoBean
    private BookingService bookingService;

    @MockitoBean
    private OwnerService ownerService;

    @Test
    void shouldShowBookingDatePage() throws Exception {

        Salon salon = mock(Salon.class);
        SalonService service = mock(SalonService.class);

        when(ownerService.findPublicSalonBySlug("magiccuts-salon"))
                .thenReturn(salon);

        when(salon.getServices())
                .thenReturn(List.of(service));

        when(service.getId())
                .thenReturn("service1");

        when(service.getName())
                .thenReturn("Haircut");

        when(salon.getOpeningHours())
                .thenReturn(List.of());

        mockMvc.perform(get("/customer/booking")
                .with(user("customer@test.com").roles("CUSTOMER"))
                .param("service", "service1")
                .param("salon", "magiccuts-salon"))
                .andExpect(status().isOk())
                .andExpect(view().name("customer/select-date"))
                .andExpect(model().attribute("service", "service1"))
                .andExpect(model().attribute("serviceName", "Haircut"))
                .andExpect(model().attribute("salon", "magiccuts-salon"))
                .andExpect(model().attributeExists("openingHours"))
                .andExpect(model().attributeExists("days"))
                .andExpect(model().attributeExists("minDate"));
    }

    @Test
    void shouldReturnToDatePageWhenSalonIsClosed() throws Exception {

        Salon salon = mock(Salon.class);
        SalonService service = mock(SalonService.class);
        OpeningDay monday = mock(OpeningDay.class);
        String appointmentDate = LocalDate.now(ZoneId.of("America/Vancouver"))
                .with(TemporalAdjusters.next(DayOfWeek.MONDAY)).toString();

        when(ownerService.findPublicSalonBySlug("magiccuts-salon"))
                .thenReturn(salon);

        when(salon.getServices())
                .thenReturn(List.of(service));

        when(service.getId())
                .thenReturn("service1");

        when(service.getName())
                .thenReturn("Haircut");

        when(monday.getDayOfWeek())
                .thenReturn(1);

        when(monday.isOpen())
                .thenReturn(false);

        when(salon.getOpeningHours())
                .thenReturn(List.of(monday));

        mockMvc.perform(get("/customer/booking/time")
                .with(user("customer@test.com").roles("CUSTOMER"))
                .param("service", "service1")
                .param("salon", "magiccuts-salon")
                .param("appointmentDate", appointmentDate))
                .andExpect(status().isOk())
                .andExpect(view().name("customer/select-date"))
                .andExpect(model().attribute(
                        "error",
                        "Sorry, salon is closed on the selected date"))
                .andExpect(model().attribute("serviceName", "Haircut"))
                .andExpect(model().attributeExists("openingHours"))
                .andExpect(model().attributeExists("days"));
    }

    @Test
    void shouldShowAvailableTimesWhenSalonIsOpen() throws Exception {

        Salon salon = mock(Salon.class);
        SalonService service = mock(SalonService.class);
        OpeningDay monday = mock(OpeningDay.class);
        String appointmentDate = LocalDate.now(ZoneId.of("America/Vancouver"))
                .with(TemporalAdjusters.next(DayOfWeek.MONDAY)).toString();

        when(ownerService.findPublicSalonBySlug("magiccuts-salon"))
                .thenReturn(salon);

        when(salon.getServices())
                .thenReturn(List.of(service));

        when(service.getId())
                .thenReturn("service1");

        when(service.getName())
                .thenReturn("Haircut");

        when(monday.getDayOfWeek())
                .thenReturn(1);

        when(monday.isOpen())
                .thenReturn(true);

        when(salon.getOpeningHours())
                .thenReturn(List.of(monday));

        when(service.getDurationMinutes()).thenReturn(90);
        when(bookingService.getAvailableTimes(salon, LocalDate.parse(appointmentDate), 90, null))
                .thenReturn(List.of("09:00", "10:00"));

        mockMvc.perform(get("/customer/booking/time")
                .with(user("customer@test.com").roles("CUSTOMER"))
                .param("service", "service1")
                .param("salon", "magiccuts-salon")
                .param("appointmentDate", appointmentDate))
                .andExpect(status().isOk())
                .andExpect(view().name("customer/select-time"))
                .andExpect(model().attribute("serviceName", "Haircut"))
                .andExpect(model().attribute("appointmentDate", appointmentDate))
                .andExpect(model().attribute(
                        "availableTimes",
                        List.of("09:00", "10:00")));
    }

    @Test
    void shouldShowBookingSummary() throws Exception {

        Salon salon = mock(Salon.class);
        SalonService service = mock(SalonService.class);
        String appointmentDate = LocalDate.now(ZoneId.of("America/Vancouver"))
                .plusDays(2).toString();

        when(ownerService.findPublicSalonBySlug("magiccuts-salon"))
                .thenReturn(salon);

        when(salon.getServices())
                .thenReturn(List.of(service));

        when(salon.getName())
                .thenReturn("Magic Cuts");

        when(service.getId())
                .thenReturn("service1");

        when(service.getName())
                .thenReturn("Haircut");

        when(service.getDurationMinutes()).thenReturn(90);
        when(bookingService.getAvailableTimes(salon, LocalDate.parse(appointmentDate), 90, null))
                .thenReturn(List.of("09:00", "10:30"));

        mockMvc.perform(get("/customer/booking/confirmation")
                .with(user("customer@test.com").roles("CUSTOMER"))
                .param("service", "service1")
                .param("salon", "magiccuts-salon")
                .param("appointmentDate", appointmentDate)
                .param("appointmentTime", "09:00"))
                .andExpect(status().isOk())
                .andExpect(view().name("customer/booking-summary"))
                .andExpect(model().attribute("salonName", "Magic Cuts"))
                .andExpect(model().attribute("serviceName", "Haircut"))
                .andExpect(model().attribute("appointmentDate", appointmentDate))
                .andExpect(model().attribute("appointmentTime", "09:00"))
                .andExpect(model().attribute("bookedService", service));

        // An unavailable start returns to the time picker with the same service duration.
        mockMvc.perform(get("/customer/booking/confirmation")
                .with(user("customer@test.com").roles("CUSTOMER"))
                .param("service", "service1")
                .param("salon", "magiccuts-salon")
                .param("appointmentDate", appointmentDate)
                .param("appointmentTime", "12:00"))
                .andExpect(view().name("customer/select-time"))
                .andExpect(model().attribute("availableTimes", List.of("09:00", "10:30")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Duration:")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("90 minutes")));
    }

    @Test
    void shouldConfirmBookingSuccessfully() throws Exception {

        Salon salon = mock(Salon.class);
        SalonService service = mock(SalonService.class);

        when(ownerService.findPublicSalonBySlug("magiccuts-salon"))
                .thenReturn(salon);
        when(ownerService.findPublicSalon("salon1"))
        .thenReturn(salon);
        when(salon.getId())
                .thenReturn("salon1");
        when(salon.getSlug())
                .thenReturn("magiccuts-salon");
        when(salon.getName()).thenReturn("Magic Cuts");

        when(salon.getServices())
                .thenReturn(List.of(service));

        when(service.getId())
                .thenReturn("service1");
        when(service.getName())
                .thenReturn("Haircut");
        /*Tests that the controller correctly handles a successful booking by simulating the booking service returning an appointment
        and checking that the customer is redirected to the booking confirmation page with the correct details */
        String appointmentDate = LocalDate.now(ZoneId.of("America/Vancouver"))
                .plusDays(2).toString();
        Appointment appointment = mock(Appointment.class);
        when(appointment.getServiceId()).thenReturn("service1");
        when(appointment.getServiceName()).thenReturn("Haircut");
        when(appointment.getAppointmentDate()).thenReturn(
                LocalDate.parse(appointmentDate));
        when(appointment.getAppointmentTime()).thenReturn("10:00");
        when(appointment.getSalonId()).thenReturn("salon1");

        when(bookingService.bookAppointment(
                "service1",
                "magiccuts-salon",
                appointmentDate,
                "10:00",
                "customer@test.com"))
                .thenReturn(appointment);

        mockMvc.perform(post("/customer/booking/confirm")
                .with(user("customer@test.com").roles("CUSTOMER"))
                .with(csrf())
                .param("service", "service1")
                .param("salon", "magiccuts-salon")
                .param("appointmentDate", appointmentDate)
                .param("appointmentTime", "10:00"))
                .andExpect(status().isOk())
                .andExpect(view().name("customer/booking-confirmation"))
                .andExpect(model().attribute("salonName", "Magic Cuts"))
                .andExpect(model().attribute("serviceName", "Haircut"))
                .andExpect(model().attribute("appointmentDate", LocalDate.parse(appointmentDate)))
                .andExpect(model().attribute("appointmentTime", "10:00"))
                .andExpect(model().attribute("bookedService", service));
    }

    @Test
    void shouldReturnToTimePageWhenBookingFails() throws Exception {

        Salon salon = mock(Salon.class);
        SalonService service = mock(SalonService.class);
        String appointmentDate = LocalDate.now(ZoneId.of("America/Vancouver"))
                .plusDays(2).toString();

        when(ownerService.findPublicSalonBySlug("magiccuts-salon"))
                .thenReturn(salon);

        when(salon.getServices())
                .thenReturn(List.of(service));

        when(service.getId())
                .thenReturn("service1");

        when(service.getName())
                .thenReturn("Haircut");

        when(service.getDurationMinutes()).thenReturn(90);
        when(bookingService.getAvailableTimes(salon, LocalDate.parse(appointmentDate), 90, null))
                .thenReturn(List.of("09:00", "10:00"));

        doThrow(new IllegalArgumentException("Appointment time is no longer available"))
                .when(bookingService)
                .bookAppointment(
                        "service1",
                        "magiccuts-salon",
                        appointmentDate,
                        "10:00",
                        "customer@test.com");

        mockMvc.perform(post("/customer/booking/confirm")
                .with(user("customer@test.com").roles("CUSTOMER"))
                .with(csrf())
                .param("service", "service1")
                .param("salon", "magiccuts-salon")
                .param("appointmentDate", appointmentDate)
                .param("appointmentTime", "10:00"))
                .andExpect(status().isOk())
                .andExpect(view().name("customer/select-time"))
                .andExpect(model().attribute(
                        "error",
                        "Appointment time is no longer available"))
                .andExpect(model().attribute("serviceName", "Haircut"))
                .andExpect(model().attribute(
                        "availableTimes",
                        List.of("09:00", "10:00")));
    }

    @Test
    void shouldReturnToDatePageWhenBookingDateIsInPast() throws Exception {

        Salon salon = mock(Salon.class);
        SalonService service = mock(SalonService.class);
        String pastDate = LocalDate.now(ZoneId.of("America/Vancouver"))
                .minusDays(1).toString();

        when(ownerService.findPublicSalonBySlug("magiccuts-salon"))
                .thenReturn(salon);

        when(salon.getServices())
                .thenReturn(List.of(service));

        when(service.getId())
                .thenReturn("service1");

        when(service.getName())
                .thenReturn("Haircut");

        doThrow(new IllegalArgumentException("Sorry, this date has already passed."))
                .when(bookingService)
                .bookAppointment(
                        "service1",
                        "magiccuts-salon",
                        pastDate,
                        "10:00",
                        "customer@test.com");

        mockMvc.perform(post("/customer/booking/confirm")
                .with(user("customer@test.com").roles("CUSTOMER"))
                .with(csrf())
                .param("service", "service1")
                .param("salon", "magiccuts-salon")
                .param("appointmentDate", pastDate)
                .param("appointmentTime", "10:00"))
                .andExpect(status().isOk())
                .andExpect(view().name("customer/select-date"))
                .andExpect(model().attribute("error", "Sorry, this date has already passed."))
                .andExpect(model().attribute("serviceName", "Haircut"))
                .andExpect(model().attributeExists("minDate"));
    }

        @Test
        void guestCanAccessBookingDatePage() throws Exception {
                Salon salon = mock(Salon.class);
                SalonService service = mock(SalonService.class);

                when(ownerService.findPublicSalonBySlug("magiccuts-salon"))
                                .thenReturn(salon);

                when(salon.getServices())
                                .thenReturn(List.of(service));

                when(service.getId())
                                .thenReturn("service1");

                when(service.getName())
                                .thenReturn("Haircut");

                when(salon.getOpeningHours())
                                .thenReturn(List.of());

                mockMvc.perform(get("/customer/booking")
                                .param("service", "service1")
                                .param("salon", "magiccuts-salon"))
                                .andExpect(status().isOk())
                                .andExpect(view().name("customer/select-date"))
                                .andExpect(model().attribute("serviceName", "Haircut"))
                                .andExpect(model().attribute("salon", "magiccuts-salon"));
        }

        @Test
        void guestCanAccessBookingTimePage() throws Exception {
                Salon salon = mock(Salon.class);
                SalonService service = mock(SalonService.class);
                OpeningDay monday = mock(OpeningDay.class);

                String appointmentDate = LocalDate.now(ZoneId.of("America/Vancouver"))
                                .with(TemporalAdjusters.next(DayOfWeek.MONDAY))
                                .toString();

                when(ownerService.findPublicSalonBySlug("magiccuts-salon"))
                                .thenReturn(salon);

                when(salon.getServices())
                                .thenReturn(List.of(service));

                when(service.getId())
                                .thenReturn("service1");

                when(service.getName())
                                .thenReturn("Haircut");

                when(monday.getDayOfWeek())
                                .thenReturn(1);

                when(monday.isOpen())
                                .thenReturn(true);

                when(salon.getOpeningHours())
                                .thenReturn(List.of(monday));

                when(service.getDurationMinutes()).thenReturn(90);
                when(bookingService.getAvailableTimes(salon, LocalDate.parse(appointmentDate), 90, null))
                                .thenReturn(List.of("09:00", "10:00"));

                mockMvc.perform(get("/customer/booking/time")
                                .param("service", "service1")
                                .param("salon", "magiccuts-salon")
                                .param("appointmentDate", appointmentDate))
                                .andExpect(status().isOk())
                                .andExpect(view().name("customer/select-time"))
                                .andExpect(model().attribute(
                                                "availableTimes",
                                                List.of("09:00", "10:00")));
        }

        @Test
        void guestMustLoginBeforeReviewingBooking() throws Exception {
                String appointmentDate = LocalDate.now(ZoneId.of("America/Vancouver"))
                        .plusDays(2).toString();

                mockMvc.perform(get("/customer/booking/confirmation")
                                .param("service", "service1")
                                .param("salon", "magiccuts-salon")
                                .param("appointmentDate", appointmentDate)
                                .param("appointmentTime", "10:00"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/login"));
        }

        @Test
        void guestBookingDetailsAreSavedBeforeLogin() throws Exception {
                String appointmentDate = LocalDate.now(ZoneId.of("America/Vancouver"))
                        .plusDays(2).toString();

                var result = mockMvc.perform(get(
                                "/customer/booking/confirmation?service={service}&salon={salon}&appointmentDate={date}&appointmentTime={time}",
                                "service1",
                                "magiccuts-salon",
                                appointmentDate,
                                "10:00"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/login"))
                                .andReturn();

                String encodedSessionId = result.getResponse().getCookie("SESSION").getValue();

                String sessionId = new String(
                                java.util.Base64.getDecoder().decode(encodedSessionId),
                                java.nio.charset.StandardCharsets.UTF_8);

                var storedSession = sessionRepository.findById(sessionId);

                var savedRequest = (org.springframework.security.web.savedrequest.SavedRequest) storedSession
                                .getAttribute("SPRING_SECURITY_SAVED_REQUEST");

                org.junit.jupiter.api.Assertions.assertNotNull(savedRequest);

                String savedUrl = savedRequest.getRedirectUrl();

                org.junit.jupiter.api.Assertions.assertTrue(savedUrl.contains("service=service1"));
                org.junit.jupiter.api.Assertions.assertTrue(savedUrl.contains("salon=magiccuts-salon"));
                org.junit.jupiter.api.Assertions.assertTrue(savedUrl.contains("appointmentDate=" + appointmentDate));
                org.junit.jupiter.api.Assertions.assertTrue(savedUrl.contains("appointmentTime=10:00"));
        }

        @Test
        void shouldReturnToTimePageWhenBookingTimeIsInPast() throws Exception {

        Salon salon = mock(Salon.class);
        SalonService service = mock(SalonService.class);

        String appointmentDate = LocalDate.now(ZoneId.of("America/Vancouver"))
                .toString();

        when(ownerService.findPublicSalonBySlug("magiccuts-salon"))
                .thenReturn(salon);

        when(salon.getServices())
                .thenReturn(List.of(service));

        when(service.getId())
                .thenReturn("service1");

        when(service.getName())
                .thenReturn("Haircut");

        when(service.getDurationMinutes()).thenReturn(90);
        when(bookingService.getAvailableTimes(salon, LocalDate.parse(appointmentDate), 90, null))
                .thenReturn(List.of("11:00", "12:00"));

        doThrow(new IllegalArgumentException(
                "Sorry, this appointment time has already passed."))
                .when(bookingService)
                .bookAppointment(
                        "service1",
                        "magiccuts-salon",
                        appointmentDate,
                        "10:00",
                        "customer@test.com");

        mockMvc.perform(post("/customer/booking/confirm")
                .with(user("customer@test.com").roles("CUSTOMER"))
                .with(csrf())
                .param("service", "service1")
                .param("salon", "magiccuts-salon")
                .param("appointmentDate", appointmentDate)
                .param("appointmentTime", "10:00"))
                .andExpect(status().isOk())
                .andExpect(view().name("customer/select-time"))
                .andExpect(model().attribute(
                        "error",
                        "Sorry, this appointment time has already passed."))
                .andExpect(model().attribute("serviceName", "Haircut"))
                .andExpect(model().attribute(
                        "availableTimes",
                        List.of("11:00", "12:00")));
        }
}
