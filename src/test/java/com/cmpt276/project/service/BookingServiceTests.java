package com.cmpt276.project.service;

import com.cmpt276.project.model.Account;
import com.cmpt276.project.model.Appointment;
import com.cmpt276.project.model.RoleType;
import com.cmpt276.project.owner.model.Salon;
import com.cmpt276.project.owner.model.SalonService;
import com.cmpt276.project.owner.service.OwnerService;
import com.cmpt276.project.repository.AccountRepository;
import com.cmpt276.project.repository.AppointmentRepository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.Clock;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.cmpt276.project.owner.model.OpeningDay;
import java.math.BigDecimal;

@ExtendWith(MockitoExtension.class)
class BookingServiceTests {
    @Mock
    private AppointmentRepository appointmentRepository;
    @Mock
    private AccountRepository accountRepository;
    @Mock
    private OwnerService ownerService;
    @InjectMocks
    private BookingService bookingService;

//test for booking past date and time
    //tests for booking for a date that has already passed
    @Test
    void shouldRejectBookingForPastDate() {
        //Create a date from yesterday
        String pastDate = LocalDate.now(ZoneId.of("America/Vancouver")).minusDays(1).toString();

        Account customer = new Account(
            "Alex Lee",
            "alex@example.com",
            "password",
            RoleType.CUSTOMER
        );
        when(accountRepository.findByEmail("alex@example.com"))
            .thenReturn(Optional.of(customer));
        Salon salon = mock(Salon.class);
        SalonService service = mock(SalonService.class);

        when(ownerService.findPublicSalonBySlug("magiccuts-salon"))
            .thenReturn(salon);
        when(ownerService.lockSalonForBooking(salon)).thenReturn(salon);
        when(salon.getServices())
            .thenReturn(List.of(service));
        when(service.getId())
            .thenReturn("service1");

        //Check that the service rejects the past appointment date
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> bookingService.bookAppointment(
                "service1",
                "magiccuts-salon",
                pastDate,
                "10:00",
                "alex@example.com"
            )
        );
        assertEquals("Sorry, this date has already passed.", exception.getMessage());
        verify(appointmentRepository, never()).save(any(Appointment.class));
    }

    @Test
    void shouldRejectBookingForPastTimeOnSameDay() {
        ZoneId zone = ZoneId.of("America/Vancouver");

        LocalDate today = LocalDate.now(zone);

        bookingService.clock = Clock.fixed(ZonedDateTime.of(today, LocalTime.of(11, 0), zone).toInstant(),zone);

        Account customer = new Account(
            "Alex Lee",
            "alex@example.com",
            "password",
            RoleType.CUSTOMER
        );

        Salon salon = createTestSalon(today);
        SalonService selectedService = mock(SalonService.class);

        salon.setServices(List.of(selectedService));

        when(accountRepository.findByEmail("alex@example.com"))
            .thenReturn(Optional.of(customer));

        when(ownerService.findPublicSalonBySlug("magiccuts-salon"))
            .thenReturn(salon);
        when(ownerService.lockSalonForBooking(salon)).thenReturn(salon);

        when(selectedService.getId())
            .thenReturn("service1");

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, 
            () -> bookingService.bookAppointment(
                "service1",
                "magiccuts-salon",
                today.toString(),
                "10:00",
                "alex@example.com"
            )
        );

        assertEquals("Sorry, this appointment time has already passed.", exception.getMessage());
        verify(appointmentRepository, never()).save(any(Appointment.class));
    }

    @Test
    void shouldExcludePastTimesWhenGettingAvailableTimes() {
        ZoneId zone = ZoneId.of("America/Vancouver");
        LocalDate today = LocalDate.now(zone);

        bookingService.clock = Clock.fixed(ZonedDateTime.of(today, LocalTime.of(11, 0), zone).toInstant(), zone );

        Salon salon = createTestSalon(today);

        when(appointmentRepository.findBySalonIdAndAppointmentDate("salon1", today))
            .thenReturn(List.of());

        List<String> availableTimes = bookingService.getAvailableTimes(salon, today, 90, null);

        //Only times at or after 11:00 AM should be available
        assertEquals(List.of("12:00", "13:30", "15:00"), availableTimes);
    }

    //Test that a customer can book a future time on the same day
    @Test
    void shouldAllowBookingForFutureTimeOnSameDay() {
        ZoneId zone = ZoneId.of("America/Vancouver");
        LocalDate today = LocalDate.now(zone);

        //Set the current time to 11:00 AM Vancouver time
        bookingService.clock = Clock.fixed(ZonedDateTime.of(today, LocalTime.of(11, 0), zone).toInstant(),zone);

        Account customer = new Account(
            "Alex Lee",
            "alex@example.com",
            "password",
            RoleType.CUSTOMER
        );

        Salon salon = createTestSalon(today);
        SalonService selectedService = mock(SalonService.class);

        salon.setServices(List.of(selectedService));

        when(accountRepository.findByEmail("alex@example.com"))
            .thenReturn(Optional.of(customer));
        when(ownerService.findPublicSalonBySlug("magiccuts-salon"))
            .thenReturn(salon);
        when(ownerService.lockSalonForBooking(salon)).thenReturn(salon);
        when(selectedService.getId())
            .thenReturn("service1");
        when(selectedService.getDurationMinutes()).thenReturn(90);
        when(selectedService.getName())
            .thenReturn("Haircut");

        when(appointmentRepository.findBySalonIdAndAppointmentDate("salon1", today))
            .thenReturn(List.of());

        bookingService.bookAppointment(
            "service1",
            "magiccuts-salon",
            today.toString(),
            "12:00",
            "alex@example.com"
        );
        verify(appointmentRepository).save(any(Appointment.class));
    }

    //Test for allowing booking an earlier time for a future date
    @Test
    void shouldAllowBookingForEarlierTimeOnFutureDate() {
        ZoneId zone = ZoneId.of("America/Vancouver");
        LocalDate today = LocalDate.now(zone);
        LocalDate tomorrow = today.plusDays(1);

        // Set the current time to 11:00 AM today
        bookingService.clock = Clock.fixed(
            ZonedDateTime.of(today, LocalTime.of(11, 0), zone).toInstant(),
            zone
        );

        Account customer = new Account(
            "Alex Lee",
            "alex@example.com",
            "password",
            RoleType.CUSTOMER
        );

        Salon salon = createTestSalon(tomorrow);
        SalonService selectedService = mock(SalonService.class);
        salon.setServices(List.of(selectedService));

        when(accountRepository.findByEmail("alex@example.com"))
            .thenReturn(Optional.of(customer));
        when(ownerService.findPublicSalonBySlug("magiccuts-salon"))
            .thenReturn(salon);
        when(ownerService.lockSalonForBooking(salon)).thenReturn(salon);
        when(selectedService.getId()).thenReturn("service1");
        when(selectedService.getDurationMinutes()).thenReturn(90);
        when(selectedService.getName()).thenReturn("Haircut");
        when(appointmentRepository.findBySalonIdAndAppointmentDate("salon1", tomorrow))
            .thenReturn(List.of());

        //9:00 AM tomorrow should be allowed, even though it is earlier than 11:00 AM today
        bookingService.bookAppointment(
            "service1",
            "magiccuts-salon",
            tomorrow.toString(),
            "09:00",
            "alex@example.com"
        );

        verify(appointmentRepository).save(any(Appointment.class));
    }

    //Test that booking an appointment for a service that doesn't exist doesn't work
    @Test
    void shouldRejectBookingForUnavailableService() {
        LocalDate futureDate = LocalDate.now(
            ZoneId.of("America/Vancouver")
        ).plusDays(7);

        Account customer = new Account(
            "Alex Lee",
            "alex@example.com",
            "password",
            RoleType.CUSTOMER
        );

        Salon salon = createTestSalon(futureDate);
        SalonService availableService = mock(SalonService.class);
        salon.setServices(List.of(availableService));

        when(accountRepository.findByEmail("alex@example.com"))
            .thenReturn(Optional.of(customer));
        when(ownerService.findPublicSalonBySlug("magiccuts-salon"))
            .thenReturn(salon);
        when(ownerService.lockSalonForBooking(salon)).thenReturn(salon);

        // The salon offers service2, not the requested service1
        when(availableService.getId()).thenReturn("service2");

        assertThrows(IllegalArgumentException.class, () ->
            bookingService.bookAppointment(
                "service1",
                "magiccuts-salon",
                futureDate.toString(),
                "11:00",
                "alex@example.com"
            )
        );

        verify(appointmentRepository, never()).save(any(Appointment.class));
    }


//Tests for editing appointment
    //Test that a customer can successfully update an appointment
    @Test
    void shouldUpdateAppointmentDateAndTime() {
        LocalDate date = LocalDate.now(ZoneId.of("America/Vancouver")).plusDays(7);

        Account customer = new Account(
            "Alex Lee",
            "alex@example.com",
            "password",
            RoleType.CUSTOMER
        );
        Appointment appointment = mock(Appointment.class);
        when(appointment.getId()).thenReturn(42);
        when(appointment.getDurationMinutes()).thenReturn(120);
        when(appointment.getSalonId()).thenReturn("salon1");

        //Set the original service details saved in the appointment
        when(appointment.getServiceId()).thenReturn("service1");
        when(appointment.getServiceName()).thenReturn("Haircut");
        when(appointment.getBookedPrice()).thenReturn(new BigDecimal("30.00"));
        when(appointment.getAppointmentTime()).thenReturn("09:00");

        Salon salon = createTestSalon(date);

        //Give the salon the same service details as the original appointment
        SalonService originalService = mock(SalonService.class);
        when(originalService.getId()).thenReturn("service1");
        when(originalService.getName()).thenReturn("Haircut");
        when(originalService.getPrice()).thenReturn(new BigDecimal("30.00"));
        when(originalService.getDurationMinutes()).thenReturn(120);

        salon.setServices(List.of(originalService));

        when(accountRepository.findByEmail("alex@example.com"))
            .thenReturn(Optional.of(customer));
        when(appointmentRepository.findByIdAndCustomer(42, customer))
            .thenReturn(Optional.of(appointment));
        when(ownerService.findPublicSalon("salon1")).thenReturn(salon);
        when(ownerService.lockSalonForBooking(salon)).thenReturn(salon);
        when(appointmentRepository.findBySalonIdAndAppointmentDate("salon1", date))
            .thenReturn(List.of(appointment));
        when(appointmentRepository.save(appointment)).thenReturn(appointment);

        bookingService.updateAppointment(42, date.toString(), "11:00", "alex@example.com");

        verify(appointment).setAppointmentDate(date);
        verify(appointment).setAppointmentTime("11:00");
        verify(appointmentRepository).save(appointment);
    }

    //Test that an unavailable time slot doesn't work
    @Test
    void shouldRejectUnavailableAppointmentTime() {
        LocalDate date = LocalDate.now(ZoneId.of("America/Vancouver")).plusDays(7);

        Account customer = new Account(
            "Alex Lee",
            "alex@example.com",
            "password",
            RoleType.CUSTOMER
        );

        Appointment appointment = mock(Appointment.class);
        when(appointment.getId()).thenReturn(42);
        when(appointment.getDurationMinutes()).thenReturn(120);
        when(appointment.getSalonId()).thenReturn("salon1");

        //Set the original service details saved in the appointment
        when(appointment.getServiceId()).thenReturn("service1");
        when(appointment.getServiceName()).thenReturn("Haircut");
        when(appointment.getBookedPrice()).thenReturn(new BigDecimal("30.00"));
        when(appointment.getAppointmentTime()).thenReturn("09:00");

        Appointment bookedAppointment = mock(Appointment.class);
        when(bookedAppointment.getId()).thenReturn(99);
        when(bookedAppointment.getDurationMinutes()).thenReturn(30);
        when(bookedAppointment.getAppointmentTime()).thenReturn("11:00");

        Salon salon = createTestSalon(date);

        //Give the salon the same service details as the original appointment
        SalonService originalService = mock(SalonService.class);
        when(originalService.getId()).thenReturn("service1");
        when(originalService.getName()).thenReturn("Haircut");
        when(originalService.getPrice()).thenReturn(new BigDecimal("30.00"));
        when(originalService.getDurationMinutes()).thenReturn(120);

        salon.setServices(List.of(originalService));

        when(accountRepository.findByEmail("alex@example.com"))
            .thenReturn(Optional.of(customer));
        when(appointmentRepository.findByIdAndCustomer(42, customer))
            .thenReturn(Optional.of(appointment));
        when(ownerService.findPublicSalon("salon1")).thenReturn(salon);
        when(ownerService.lockSalonForBooking(salon)).thenReturn(salon);
        when(appointmentRepository.findBySalonIdAndAppointmentDate("salon1", date))
            .thenReturn(List.of(bookedAppointment));

        assertThrows(IllegalArgumentException.class, () ->
            bookingService.updateAppointment(42, date.toString(), "11:00", "alex@example.com")
        );
        //check that the original appointment was not changed
        verify(appointment, never()).setAppointmentDate(any());
        verify(appointment, never()).setAppointmentTime(any());
        verify(appointmentRepository, never()).save(any(Appointment.class));
    }

    //Test that editing to a past date doesn't work
    @Test
    void shouldRejectUpdatingAppointmentToPastDate() {
        LocalDate pastDate = LocalDate.now(ZoneId.of("America/Vancouver")).minusDays(1);

        Account customer = new Account(
            "Alex Lee",
            "alex@example.com",
            "password",
            RoleType.CUSTOMER
        );

        Appointment appointment = mock(Appointment.class);
        when(accountRepository.findByEmail("alex@example.com"))
            .thenReturn(Optional.of(customer));
        when(appointmentRepository.findByIdAndCustomer(42, customer))
            .thenReturn(Optional.of(appointment));

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () ->
            bookingService.updateAppointment(
                42, pastDate.toString(), "11:00", "alex@example.com"
            )
        );

        //Confirm that the past date validation caused the rejection
        assertEquals("Sorry, this date has already passed.", exception.getMessage());

        verify(appointment, never()).setAppointmentDate(any());
        verify(appointment, never()).setAppointmentTime(any());
        verify(appointmentRepository, never()).save(any(Appointment.class));
    }

    //Test that editing an appoitment to a time that has already passed on the same day doesn't work
    @Test
    void shouldRejectReschedulingToAnEarlierTimeOnTheSameDay() {
        ZoneId zone = ZoneId.of("America/Vancouver");
        LocalDate today = LocalDate.now(zone);

        //Set the current time to 11:00 AM
        bookingService.clock = Clock.fixed(
            ZonedDateTime.of(today, LocalTime.of(11, 0), zone).toInstant(), zone
        );

        Account customer = new Account(
            "Alex Lee",
            "alex@example.com",
            "password",
            RoleType.CUSTOMER
        );

        Appointment appointment = mock(Appointment.class);

        when(accountRepository.findByEmail("alex@example.com"))
            .thenReturn(Optional.of(customer));
        when(appointmentRepository.findByIdAndCustomer(42, customer))
            .thenReturn(Optional.of(appointment));

        //Attempt to reschedule to 10:00 AM, which has already passed
        IllegalArgumentException exception = assertThrows(
            IllegalArgumentException.class,
            () -> bookingService.updateAppointment(
                42, today.toString(), "10:00", "alex@example.com"
            )
        );

        assertEquals("Sorry, this appointment time has already passed.", exception.getMessage());

        //Make sure the original appointment was not changed
        verify(appointment, never()).setAppointmentDate(any());
        verify(appointment, never()).setAppointmentTime(any());
        verify(appointmentRepository, never()).save(any(Appointment.class));
    }

    //Test that edting an appointment that belongs to another customer doesn't work
    @Test
    void shouldRejectUpdatingAnotherCustomersAppointment() {
        Account customer = new Account(
            "Alex Lee",
            "alex@example.com",
            "password",
            RoleType.CUSTOMER
        );

        when(accountRepository.findByEmail("alex@example.com"))
            .thenReturn(Optional.of(customer));

        // The appointment does not belong to this customer
        when(appointmentRepository.findByIdAndCustomer(42, customer))
            .thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () ->
            bookingService.updateAppointment(
                42,
                LocalDate.now(ZoneId.of("America/Vancouver")).plusDays(7).toString(),
                "11:00",
                "alex@example.com"
            )
        );

        verify(appointmentRepository, never()).save(any(Appointment.class));
    }

    //Test that editing an appointment that doesn't exist doesn't work
    @Test
    void shouldRejectUpdatingNonexistentAppointment() {
        Account customer = new Account(
            "Alex Lee",
            "alex@example.com",
            "password",
            RoleType.CUSTOMER
        );

        when(accountRepository.findByEmail("alex@example.com"))
            .thenReturn(Optional.of(customer));

        // Appointment ID 999 does not exist for this customer
        when(appointmentRepository.findByIdAndCustomer(999, customer))
            .thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () ->
            bookingService.updateAppointment(
                999,
                LocalDate.now(ZoneId.of("America/Vancouver")).plusDays(7).toString(),
                "11:00",
                "alex@example.com"
            )
        );

        verify(appointmentRepository, never()).save(any(Appointment.class));
    }


    //helper method for a salon with 9-5 opening hours
    private Salon createTestSalon(LocalDate date) {
        Salon salon = new Salon();
        salon.setId("salon1");
        salon.setSlug("magiccuts-salon");

        OpeningDay openingDay = new OpeningDay();
        openingDay.setDayOfWeek(date.getDayOfWeek().getValue());
        openingDay.setOpen(true);
        openingDay.setStartTime("09:00");
        openingDay.setEndTime("17:00");

        salon.setOpeningHours(List.of(openingDay));
        return salon;
    }


// Tests for cancelling appointments
    //Test that a customer can  cancel their own appointment
    @Test
    void shouldCancelOwnAppointment() {
        Account customer = new Account(
            "Alex Lee",
            "alex@example.com",
            "password",
            RoleType.CUSTOMER
        );
        Appointment appointment = mock(Appointment.class);

        when(accountRepository.findByEmail("alex@example.com"))
            .thenReturn(Optional.of(customer));
        when(appointmentRepository.findByIdAndCustomer(42, customer))
            .thenReturn(Optional.of(appointment));

        bookingService.cancelAppointment(42, "alex@example.com");

        // Check that the appointment was deleted
        verify(appointmentRepository).delete(appointment);
    }


    //Test that a customer cannot cancel another customer's appointment
    @Test
    void shouldRejectCancellingAnotherCustomersAppointment() {
        Account customer = new Account(
            "Alex Lee",
            "alex@example.com",
            "password",
            RoleType.CUSTOMER
        );
        when(accountRepository.findByEmail("alex@example.com"))
            .thenReturn(Optional.of(customer));
        when(appointmentRepository.findByIdAndCustomer(42, customer))
            .thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () ->
            bookingService.cancelAppointment(42, "alex@example.com")
        );
        // Check that no appointment was deleted
        verify(appointmentRepository, never()).delete(any(Appointment.class));
    }
}

