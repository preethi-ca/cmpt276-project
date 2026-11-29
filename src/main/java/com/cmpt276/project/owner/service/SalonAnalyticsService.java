package com.cmpt276.project.owner.service;

import com.cmpt276.project.model.Appointment;
import com.cmpt276.project.repository.AppointmentRepository;
import org.springframework.stereotype.Service;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import com.cmpt276.project.owner.model.Salon;
import java.util.List;
import java.time.DayOfWeek;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Locale;
import java.time.LocalDate;
import java.util.LinkedHashMap;

@Service
public class SalonAnalyticsService {

    private final AppointmentRepository appointmentRepository;

    public SalonAnalyticsService(AppointmentRepository appointmentRepository) {
        this.appointmentRepository = appointmentRepository;
    }

    public Set<Integer> getReturningAppointmentIds(String salonId, List<Appointment> schedule, LocalDateTime now) {
        if (schedule.isEmpty()) {
            return Set.of();
        }
        var customerIds = schedule.stream().map(visit -> visit.getCustomer().getId()).distinct().toList();
        var history = appointmentRepository.findBySalonIdAndCustomer_IdInAndAppointmentDateLessThanEqual(
                salonId, customerIds, now.toLocalDate());
        Map<Integer, LocalDateTime> firstCompletedEnd = new HashMap<>();
        for (Appointment visit : history) {
            LocalDateTime end = visit.getEndDateTime();
            if (!end.isAfter(now)) {
                firstCompletedEnd.merge(visit.getCustomer().getId(), end,
                        (first, other) -> first.isBefore(other) ? first : other);
            }
        }

        // A completed visit counts only for later appointments, never for its own row.
        Set<Integer> returning = new HashSet<>();
        for (Appointment visit : schedule) {
            LocalDateTime firstEnd = firstCompletedEnd.get(visit.getCustomer().getId());
            if (firstEnd != null && !firstEnd.isAfter(visit.getStartDateTime())) {
                returning.add(visit.getId());
            }
        }
        return returning;
    }

    public int getTotalAppointments(String salonId) {
        List<Appointment> appointments = appointmentRepository.findBySalonId(salonId);
        return appointments.size();
    }

    public int getTotalAppointments(
            String salonId,
            LocalDate startDate,
            LocalDate endDate) {

        return (int) appointmentRepository
                .countBySalonIdAndAppointmentDateBetween(
                        salonId,
                        startDate,
                        endDate);
    }

    public String getMostPopularService(String salonId) {
        List<Appointment> appointments = appointmentRepository.findBySalonId(salonId);
        Map<String, Integer> serviceCounts = new HashMap<>();

        for (Appointment appointment : appointments) {
            String serviceKey = getServiceGroupingKey(appointment);

            serviceCounts.put(
                    serviceKey,
                    serviceCounts.getOrDefault(serviceKey, 0) + 1);
        }

        String mostPopularService = "No appointments";
        int highestCount = 0;

        for (Map.Entry<String, Integer> entry : serviceCounts.entrySet()) {
            if (entry.getValue() > highestCount) {
                highestCount = entry.getValue();
                mostPopularService = getServiceDisplayName(appointments, entry.getKey());
            }
        }
        return mostPopularService;

    }

    public String getMostPopularService(
            String salonId,
            LocalDate startDate,
            LocalDate endDate) {

        List<Appointment> appointments = appointmentRepository.findBySalonIdAndAppointmentDateBetween(
                salonId,
                startDate,
                endDate);

        Map<String, Integer> serviceCounts = new HashMap<>();

        for (Appointment appointment : appointments) {
            String serviceKey = getServiceGroupingKey(appointment);

            serviceCounts.put(
                    serviceKey,
                    serviceCounts.getOrDefault(serviceKey, 0) + 1);
        }

        String mostPopularService = "No appointments";
        int highestCount = 0;

        for (Map.Entry<String, Integer> entry : serviceCounts.entrySet()) {
            if (entry.getValue() > highestCount) {
                highestCount = entry.getValue();
                mostPopularService = getServiceDisplayName(appointments, entry.getKey());
            }
        }

        return mostPopularService;
    }

    public String getBusiestTime(String salonId) {
        List<Appointment> appointments = appointmentRepository.findBySalonId(salonId);
        Map<String, Integer> timeCounts = new HashMap<>();

        for (Appointment appointment : appointments) {
            String appointmentTime = appointment.getAppointmentTime();

            timeCounts.put(
                    appointmentTime,
                    timeCounts.getOrDefault(appointmentTime, 0) + 1);
        }

        String busiestTime = "No appointments";
        int highestCount = 0;

        for (Map.Entry<String, Integer> entry : timeCounts.entrySet()) {
            if (entry.getValue() > highestCount) {
                highestCount = entry.getValue();
                busiestTime = entry.getKey();
            }
        }
        return busiestTime;

    }

    public String getBusiestTime(
            String salonId,
            LocalDate startDate,
            LocalDate endDate) {

        List<Appointment> appointments = appointmentRepository.findBySalonIdAndAppointmentDateBetween(
                salonId,
                startDate,
                endDate);

        Map<String, Integer> timeCounts = new HashMap<>();

        for (Appointment appointment : appointments) {
            String appointmentTime = appointment.getAppointmentTime();

            timeCounts.put(
                    appointmentTime,
                    timeCounts.getOrDefault(appointmentTime, 0) + 1);
        }

        String busiestTime = "No appointments";
        int highestCount = 0;

        for (Map.Entry<String, Integer> entry : timeCounts.entrySet()) {
            if (entry.getValue() > highestCount) {
                highestCount = entry.getValue();
                busiestTime = entry.getKey();
            }
        }

        return busiestTime;
    }

    public String getBusiestDay(String salonId) {
        List<Appointment> appointments = appointmentRepository.findBySalonId(salonId);
        Map<DayOfWeek, Integer> dayCounts = new HashMap<>();

        for (Appointment appointment : appointments) {
            if (appointment.getAppointmentDate() != null) {
                DayOfWeek day = appointment.getAppointmentDate().getDayOfWeek();

                dayCounts.put(
                        day,
                        dayCounts.getOrDefault(day, 0) + 1);
            }
        }

        DayOfWeek busiestDay = null;
        int highestCount = 0;

        for (Map.Entry<DayOfWeek, Integer> entry : dayCounts.entrySet()) {
            if (entry.getValue() > highestCount) {
                highestCount = entry.getValue();
                busiestDay = entry.getKey();
            }
        }

        if (busiestDay == null) {
            return "No appointments";
        }

        return busiestDay.getDisplayName(TextStyle.FULL, Locale.ENGLISH);
    }

    public String getBusiestDay(
            String salonId,
            LocalDate startDate,
            LocalDate endDate) {

        List<Appointment> appointments = appointmentRepository.findBySalonIdAndAppointmentDateBetween(
                salonId,
                startDate,
                endDate);

        Map<DayOfWeek, Integer> dayCounts = new HashMap<>();

        for (Appointment appointment : appointments) {
            if (appointment.getAppointmentDate() != null) {
                DayOfWeek day = appointment.getAppointmentDate().getDayOfWeek();

                dayCounts.put(
                        day,
                        dayCounts.getOrDefault(day, 0) + 1);
            }
        }

        DayOfWeek busiestDay = null;
        int highestCount = 0;

        for (Map.Entry<DayOfWeek, Integer> entry : dayCounts.entrySet()) {
            if (entry.getValue() > highestCount) {
                highestCount = entry.getValue();
                busiestDay = entry.getKey();
            }
        }

        if (busiestDay == null) {
            return "No appointments";
        }

        return busiestDay.getDisplayName(TextStyle.FULL, Locale.ENGLISH);
    }

    public Map<LocalDate, Integer> getBookingTrends(
            String salonId,
            LocalDate startDate,
            LocalDate endDate) {

        List<Appointment> appointments = appointmentRepository.findBySalonIdAndAppointmentDateBetween(
                salonId,
                startDate,
                endDate);

        Map<LocalDate, Integer> bookingTrends = new LinkedHashMap<>();

        LocalDate currentDate = startDate;

        while (!currentDate.isAfter(endDate)) {
            bookingTrends.put(currentDate, 0);
            currentDate = currentDate.plusDays(1);
        }

        for (Appointment appointment : appointments) {
            LocalDate appointmentDate = appointment.getAppointmentDate();

            if (appointmentDate != null) {
                bookingTrends.put(
                        appointmentDate,
                        bookingTrends.getOrDefault(appointmentDate, 0) + 1);
            }
        }

        return bookingTrends;
    }

    public Map<LocalDate, BigDecimal> getRevenueTrends(
            String salonId,
            LocalDate startDate,
            LocalDate endDate) {

        List<Appointment> appointments = appointmentRepository.findBySalonIdAndAppointmentDateBetween(
                salonId,
                startDate,
                endDate);

        Map<LocalDate, BigDecimal> revenueTrends = new LinkedHashMap<>();

        LocalDate currentDate = startDate;

        while (!currentDate.isAfter(endDate)) {
            revenueTrends.put(currentDate, BigDecimal.ZERO);
            currentDate = currentDate.plusDays(1);
        }

        for (Appointment appointment : appointments) {
            LocalDate appointmentDate = appointment.getAppointmentDate();

            if (appointmentDate != null && appointment.getBookedPrice() != null) {
                revenueTrends.put(
                        appointmentDate,
                        revenueTrends.getOrDefault(
                                appointmentDate,
                                BigDecimal.ZERO)
                                .add(appointment.getBookedPrice()));
            }
        }

        return revenueTrends;
    }

    public Map<String, BigDecimal> getWeeklyRevenueTrends(
            String salonId,
            LocalDate startDate,
            LocalDate endDate) {

        List<Appointment> appointments = appointmentRepository.findBySalonIdAndAppointmentDateBetween(
                salonId,
                startDate,
                endDate);

        Map<String, BigDecimal> weeklyRevenue = new LinkedHashMap<>();

        LocalDate currentDate = startDate;

        while (!currentDate.isAfter(endDate)) {
            String weekLabel = getWeekLabel(currentDate, startDate, endDate);

            weeklyRevenue.putIfAbsent(weekLabel, BigDecimal.ZERO);

            currentDate = currentDate.plusDays(1);
        }

        for (Appointment appointment : appointments) {
            if (appointment.getAppointmentDate() != null
                    && appointment.getBookedPrice() != null) {

                String weekLabel = getWeekLabel(
                        appointment.getAppointmentDate(), startDate, endDate);

                weeklyRevenue.put(
                        weekLabel,
                        weeklyRevenue.getOrDefault(
                                weekLabel,
                                BigDecimal.ZERO)
                                .add(appointment.getBookedPrice()));
            }
        }

        return weeklyRevenue;
    }

    public Map<String, Integer> getWeeklyBookingTrends(
            String salonId,
            LocalDate startDate,
            LocalDate endDate) {

        List<Appointment> appointments = appointmentRepository.findBySalonIdAndAppointmentDateBetween(
                salonId,
                startDate,
                endDate);

        Map<String, Integer> weeklyTrends = new LinkedHashMap<>();

        LocalDate currentDate = startDate;

        while (!currentDate.isAfter(endDate)) {
            String weekLabel = getWeekLabel(currentDate, startDate, endDate);

            weeklyTrends.putIfAbsent(weekLabel, 0);

            currentDate = currentDate.plusDays(1);
        }

        for (Appointment appointment : appointments) {
            if (appointment.getAppointmentDate() != null) {

                String weekLabel = getWeekLabel(
                        appointment.getAppointmentDate(), startDate, endDate);

                weeklyTrends.put(
                        weekLabel,
                        weeklyTrends.getOrDefault(weekLabel, 0) + 1);
            }
        }

        return weeklyTrends;
    }

    public BigDecimal getEstimatedRevenue(Salon salon) {
        List<Appointment> appointments = appointmentRepository.findBySalonId(salon.getId());

        BigDecimal totalRevenue = BigDecimal.ZERO;

        for (Appointment appointment : appointments) {
            if (appointment.getBookedPrice() != null) {
                totalRevenue = totalRevenue.add(appointment.getBookedPrice());
            }
        }

        return totalRevenue;
    }

    public BigDecimal getEstimatedRevenue(
            Salon salon,
            LocalDate startDate,
            LocalDate endDate) {

        List<Appointment> appointments = appointmentRepository.findBySalonIdAndAppointmentDateBetween(
                salon.getId(),
                startDate,
                endDate);

        BigDecimal totalRevenue = BigDecimal.ZERO;

        for (Appointment appointment : appointments) {
            if (appointment.getBookedPrice() != null) {
                totalRevenue = totalRevenue.add(appointment.getBookedPrice());
            }
        }

        return totalRevenue;
    }

    public String getBusiestDayInsight(
            String salonId,
            LocalDate startDate,
            LocalDate endDate) {

        List<Appointment> appointments = appointmentRepository.findBySalonIdAndAppointmentDateBetween(
                salonId,
                startDate,
                endDate);

        if (appointments.size() < 5) {
            return "Not enough booking data for an insight yet.";
        }

        Map<DayOfWeek, Integer> dayCounts = new HashMap<>();

        for (Appointment appointment : appointments) {
            if (appointment.getAppointmentDate() != null) {
                DayOfWeek day = appointment.getAppointmentDate().getDayOfWeek();

                dayCounts.put(
                        day,
                        dayCounts.getOrDefault(day, 0) + 1);
            }
        }

        DayOfWeek busiestDay = null;
        int highestCount = 0;

        for (Map.Entry<DayOfWeek, Integer> entry : dayCounts.entrySet()) {
            if (entry.getValue() > highestCount) {
                busiestDay = entry.getKey();
                highestCount = entry.getValue();
            }
        }

        if (busiestDay == null) {
            return "Not enough booking data for an insight yet.";
        }

        double percentage = (highestCount * 100.0) / appointments.size();

        if (percentage < 40.0) {
            return "Bookings are fairly evenly distributed across the week.";
        }

        String dayName = busiestDay.getDisplayName(
                TextStyle.FULL,
                Locale.ENGLISH);

        return dayName + " accounts for "
                + Math.round(percentage)
                + "% of appointments. Consider adding more availability on "
                + dayName + ".";
    }

    public String getPopularServiceInsight(
            String salonId,
            LocalDate startDate,
            LocalDate endDate) {

        List<Appointment> appointments = appointmentRepository.findBySalonIdAndAppointmentDateBetween(
                salonId,
                startDate,
                endDate);

        if (appointments.size() < 5) {
            return "Not enough booking data for an insight yet.";
        }

        Map<String, Integer> serviceCounts = new HashMap<>();

        for (Appointment appointment : appointments) {
            String serviceKey = getServiceGroupingKey(appointment);

            serviceCounts.put(
                    serviceKey,
                    serviceCounts.getOrDefault(serviceKey, 0) + 1);
        }

        String topService = null;
        int highestCount = 0;

        for (Map.Entry<String, Integer> entry : serviceCounts.entrySet()) {
            if (entry.getValue() > highestCount) {
                topService = getServiceDisplayName(appointments, entry.getKey());
                highestCount = entry.getValue();
            }
        }

        if (topService == null) {
            return "Not enough booking data for an insight yet.";
        }

        double percentage = (highestCount * 100.0) / appointments.size();

        if (percentage < 40.0) {
            return "Bookings are spread across multiple services.";
        }

        return topService + " makes up "
                + Math.round(percentage)
                + "% of appointments. Consider highlighting this service in promotions.";
    }

    public String getBookingTrendInsight(
            String salonId,
            LocalDate startDate,
            LocalDate endDate) {

        long days = java.time.temporal.ChronoUnit.DAYS
                .between(startDate, endDate) + 1;

        LocalDate previousEndDate = startDate.minusDays(1);
        LocalDate previousStartDate = startDate.minusDays(days);

        int currentBookings = getTotalAppointments(
                salonId, startDate, endDate);

        int previousBookings = getTotalAppointments(
                salonId, previousStartDate, previousEndDate);

        if (previousBookings < 5) {
            return "Not enough booking history to compare periods.";
        }

        double percentageChange = ((currentBookings - previousBookings) * 100.0)
                / previousBookings;

        if (percentageChange >= 15) {
            return "Bookings increased by "
                    + Math.round(percentageChange)
                    + "% compared to the previous period.";
        }

        if (percentageChange <= -15) {
            return "Bookings decreased by "
                    + Math.round(Math.abs(percentageChange))
                    + "% compared to the previous period. Consider running a promotion.";
        }

        return "Booking levels have remained relatively stable.";
    }

    private String getServiceGroupingKey(Appointment appointment) {
        String serviceId = appointment.getServiceId();

        if (serviceId != null && !serviceId.isBlank()) {
            return "id:" + serviceId;
        }

        return "name:" + appointment.getServiceName();
    }

    private String getServiceDisplayName(
            List<Appointment> appointments, String groupingKey) {

        Appointment latest = null;

        for (Appointment appointment : appointments) {
            if (groupingKey.equals(getServiceGroupingKey(appointment))) {
                if (latest == null ||
                        (appointment.getAppointmentDate() != null &&
                                (latest.getAppointmentDate() == null ||
                                        appointment.getAppointmentDate()
                                                .isAfter(latest.getAppointmentDate())))) {
                    latest = appointment;
                }
            }
        }

        return latest != null ? latest.getServiceName() : "Unknown service";
    }

    private String getWeekLabel(
            LocalDate date,
            LocalDate startDate,
            LocalDate endDate) {

        LocalDate weekStart = date.minusDays(
                date.getDayOfWeek().getValue() - 1);

        LocalDate weekEnd = weekStart.plusDays(6);

        if (weekStart.isBefore(startDate)) {
            weekStart = startDate;
        }

        if (weekEnd.isAfter(endDate)) {
            weekEnd = endDate;
        }

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH);

        return weekStart.format(formatter)
                + " – "
                + weekEnd.format(formatter);
    }

}
