package com.cmpt276.project.service;

import java.time.LocalDate;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import com.cmpt276.project.model.Account;
import com.cmpt276.project.model.Appointment;
import com.cmpt276.project.repository.AccountRepository;
import com.cmpt276.project.repository.AppointmentRepository;
import com.cmpt276.project.owner.model.Salon;
import com.cmpt276.project.owner.model.SalonService;
import com.cmpt276.project.owner.service.OwnerService;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.Clock;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import java.util.Objects;
import com.cmpt276.project.owner.model.OpeningDay;

@Service
public class BookingService {
    private final AppointmentRepository appointmentRepository;
    private final AccountRepository accountRepository;
    private final OwnerService ownerService;

    private static final ZoneId SALON_TIME_ZONE = ZoneId.of("America/Vancouver");
    Clock clock = Clock.system(SALON_TIME_ZONE);

    public BookingService(AppointmentRepository appointmentRepository, AccountRepository accountRepository,
            OwnerService ownerService) {
        this.appointmentRepository = appointmentRepository;
        this.accountRepository = accountRepository;
        this.ownerService = ownerService;
    }

    // Use a fresh view of appointments after acquiring the same salon lock used for rescheduling.
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Appointment bookAppointment(String serviceId, String salonSlug, String appointmentDate,
            String appointmentTime, String customerEmail) {
        Optional<Account> customerOpt = accountRepository.findByEmail(customerEmail);
        if (!customerOpt.isPresent()) {
            throw new IllegalArgumentException("Customer account not found");
        }
        Account customer = customerOpt.get();

        Salon salon = ownerService.lockSalonForBooking(ownerService.findPublicSalonBySlug(salonSlug));
        SalonService selectedService = null;
        for (SalonService service : salon.getServices()) {
            if (service.getId().equals(serviceId)) {
                selectedService = service;
                break;
            }
        }
        if (selectedService == null) {
            throw new IllegalArgumentException("Service not found in this salon");
        }

        ZonedDateTime now = ZonedDateTime.now(clock);
        LocalDate date = LocalDate.parse(appointmentDate);
        if (date.isBefore(now.toLocalDate())) {
            throw new IllegalArgumentException("Sorry, this date has already passed.");
        }
        LocalDateTime selectedDateTime = LocalDateTime.of(date, LocalTime.parse(appointmentTime));
        if (selectedDateTime.isBefore(now.toLocalDateTime())) {
            throw new IllegalArgumentException("Sorry, this appointment time has already passed.");
        }

        int durationMinutes = selectedService.getDurationMinutes();
        List<String> availableTimes = getAvailableTimes(salon, date, durationMinutes, null);
        if (!availableTimes.contains(appointmentTime)) {
            throw new IllegalArgumentException("Sorry, this appointment time is no longer available");
        }
        Appointment appointment = new Appointment(
                selectedService.getName(),
                selectedService.getId(),
                salon.getId(),
                date,
                appointmentTime,
                customer,
                selectedService.getPrice(),
                durationMinutes);

        return appointmentRepository.save(appointment);
    }

    // Update an appointment's date and time without changing its service (edit page)
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Appointment updateAppointment(int appointmentId, String appointmentDate, String appointmentTime,
            String customerEmail) {
        Optional<Account> customerOpt = accountRepository.findByEmail(customerEmail);
        if (!customerOpt.isPresent()) {
            throw new IllegalArgumentException("Customer account not found");
        }
        Account customer = customerOpt.get();

        Optional<Appointment> appointmentOpt = appointmentRepository.findByIdAndCustomer(appointmentId, customer);
        if (!appointmentOpt.isPresent()) {
            throw new IllegalArgumentException("Appointment not found");
        }
        Appointment appointment = appointmentOpt.get();

        // Check that the new date is valid and the selected time is available
        ZonedDateTime now = ZonedDateTime.now(clock);
        LocalDate date = LocalDate.parse(appointmentDate);
        if (date.isBefore(now.toLocalDate())) {
            throw new IllegalArgumentException("Sorry, this date has already passed.");
        }
        LocalDateTime selectedDateTime = LocalDateTime.of(date, LocalTime.parse(appointmentTime));
        if (selectedDateTime.isBefore(now.toLocalDateTime())) {
            throw new IllegalArgumentException("Sorry, this appointment time has already passed.");
        }
        //Check whether the original service details have changed
        Salon salon = ownerService.lockSalonForBooking(
            ownerService.findPublicSalon(appointment.getSalonId()));
        if (hasServiceChanged(appointment, salon)) {
            throw new IllegalArgumentException(
                    "This appointment can no longer be edited because the service details have changed. "
                    + "You can keep your original appointment or cancel it."
            );
        }

        List<String> availableTimes = getAvailableTimes(salon, date, appointment.getDurationMinutes(), appointment.getId(), appointment.getAppointmentTime());
        if (!availableTimes.contains(appointmentTime)) {
            throw new IllegalArgumentException("Sorry, this appointment time is no longer available.");
        }
        appointment.setAppointmentDate(date);
        appointment.setAppointmentTime(appointmentTime);
        return appointmentRepository.save(appointment);
    }

    public List<String> getAvailableTimes(Salon salon, LocalDate date, int durationMinutes, Integer excludedAppointmentId) {
       return getAvailableTimes(salon, date, durationMinutes, excludedAppointmentId, null);
    }

    //Allows the original appointment time to remain available when editing.
    public List<String> getAvailableTimes(Salon salon, LocalDate date, int durationMinutes,
            Integer excludedAppointmentId, String preferredTime) {
        
        if (durationMinutes <= 0) {
            throw new IllegalArgumentException("Service duration must be greater than zero");
        }

        int selectedDay = date.getDayOfWeek().getValue();
        OpeningDay selectedHours = null;
        for (OpeningDay day : salon.getOpeningHours()) {
            if (day.getDayOfWeek() == selectedDay && day.isOpen()) {
                selectedHours = day;
                break;
            }
        }
        if (selectedHours == null) {
            return new ArrayList<>();
        }
        LocalTime openingTime = LocalTime.parse(selectedHours.getStartTime());
        LocalTime closingTime = LocalTime.parse(selectedHours.getEndTime());
      
        List<String> availableTimes = new ArrayList<>();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("HH:mm");
        ZonedDateTime now = ZonedDateTime.now(clock);


        int openingMinute = openingTime.getHour() * 60 + openingTime.getMinute();
        int closingMinute = closingTime.getHour() * 60 + closingTime.getMinute();

        List<Appointment> existingAppointments = new ArrayList<>(
                appointmentRepository.findBySalonIdAndAppointmentDate(salon.getId(), date)
        );
        //Sort appointments by their starting times
        existingAppointments.sort((first, second) ->
                LocalTime.parse(first.getAppointmentTime())
                        .compareTo(LocalTime.parse(second.getAppointmentTime())));
        TreeSet<Integer> possibleTimes = new TreeSet<>();
    
        int blockStart = openingMinute;

        for (Appointment appointment : existingAppointments) {

            //Do not count the appointment currently being edited
            if (excludedAppointmentId != null
                    && appointment.getId() == excludedAppointmentId) {
                continue;
            }

            LocalTime bookedTime = LocalTime.parse(appointment.getAppointmentTime());
            int bookedStart = bookedTime.getHour() * 60 + bookedTime.getMinute();
            int bookedEnd = bookedStart + appointment.getDurationMinutes();

            if (bookedEnd <= openingMinute || bookedStart >= closingMinute) {
                continue;
            }

            //Generate slots inside the available block before this appointment
            if (bookedStart > blockStart) {
                for (int minute = blockStart;
                        minute + durationMinutes <= bookedStart;
                        minute += durationMinutes) {
                    possibleTimes.add(minute);
                }
            }

            //Start the next available block after this appointment ends
            blockStart = Math.max(blockStart, bookedEnd);
        }

        //generate slots in the final available block before closing.
        for (int minute = blockStart;
                minute + durationMinutes <= closingMinute;
                minute += durationMinutes) {
            possibleTimes.add(minute);
        }
        
        //Keep the customer's original appointment time as an option when editing.
        if (preferredTime != null) {
            LocalTime originalTime = LocalTime.parse(preferredTime);
            int originalMinute = originalTime.getHour() * 60 + originalTime.getMinute();
            possibleTimes.add(originalMinute);
        }

        //Check every possible time before displaying it.
        for (int minute : possibleTimes) {
            //Make sure the entire service fits within the salon's opening hours
            if (minute < openingMinute || minute + durationMinutes > closingMinute) {
                continue;
            }
            LocalTime currentTime = LocalTime.of(minute / 60, minute % 60);
            LocalDateTime selectedDateTime = LocalDateTime.of(date, currentTime);
            if (selectedDateTime.isBefore(now.toLocalDateTime())) {
                continue;
            }
            boolean alreadyBooked = false;
            for (Appointment appointment : existingAppointments) {
                // do not count the current appointment being edited as booked, so its current
                // time slot is still available
                if (excludedAppointmentId != null && appointment.getId() == excludedAppointmentId) {
                    continue;
                }
                LocalTime bookedTime = LocalTime.parse(appointment.getAppointmentTime());
                int bookedStart = bookedTime.getHour() * 60 + bookedTime.getMinute();
                int bookedEnd = bookedStart + appointment.getDurationMinutes();
                if (minute < bookedEnd && bookedStart < minute + durationMinutes) {
                    alreadyBooked = true;
                    break;
                }
            }
            if (!alreadyBooked) {
                availableTimes.add(currentTime.format(formatter));
            }
        }
        return availableTimes;
    }

    // Cancel an appointment
    @Transactional
    public Appointment cancelAppointment(int appointmentId, String customerEmail) {
        Optional<Account> customerOpt = accountRepository.findByEmail(customerEmail);
        if (!customerOpt.isPresent()) {
            throw new IllegalArgumentException("Customer account not found");
        }
        Account customer = customerOpt.get();
        Optional<Appointment> appointmentOpt = appointmentRepository.findByIdAndCustomer(appointmentId, customer);

        if (!appointmentOpt.isPresent()) {
            throw new IllegalArgumentException("Appointment not found");
        }

        // Delete the appointment from the database
        Appointment appointment = appointmentOpt.get();
        appointmentRepository.delete(appointment);
        return appointment;
    }

    //Check whether the salon owner changed or removed the original service.
    public boolean hasServiceChanged(Appointment appointment, Salon salon) {

        if (salon == null || salon.getServices() == null) {
            return true;
        }
        SalonService currentService = null;

        //find the current version of the service that the customer booked
        for (SalonService service : salon.getServices()) {
            if (Objects.equals(service.getId(), appointment.getServiceId())) {
                currentService = service;
                break;
            }
        }

        //The service was deleted or can no longer be found
        if (currentService == null) {
            return true;
        }

        //check whether the name, price, or duration has changed.
        boolean nameChanged = !Objects.equals(appointment.getServiceName(), currentService.getName());

        boolean priceChanged = appointment.getBookedPrice() == null
            ? currentService.getPrice() != null
            : currentService.getPrice() == null
                || appointment.getBookedPrice().compareTo(currentService.getPrice()) != 0;

        boolean durationChanged = appointment.getDurationMinutes()
            != currentService.getDurationMinutes();

        return nameChanged || priceChanged || durationChanged;
    }
}
