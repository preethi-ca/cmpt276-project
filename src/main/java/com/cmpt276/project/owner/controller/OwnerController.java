package com.cmpt276.project.owner.controller;

import com.cmpt276.project.owner.auth.CurrentOwner;
import com.cmpt276.project.owner.model.OpeningDay;
import com.cmpt276.project.owner.model.Salon;
import com.cmpt276.project.owner.model.SalonService;
import com.cmpt276.project.owner.service.OwnerService;

import java.math.BigDecimal;
import com.cmpt276.project.repository.AppointmentRepository;
import com.cmpt276.project.model.AppointmentFeedback;
import com.cmpt276.project.service.AppointmentFeedbackService;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.core.env.Environment;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.multipart.MultipartFile;
import com.cmpt276.project.owner.service.SalonAnalyticsService;
import java.util.Map;

@Controller
@RequestMapping("/owner")
public class OwnerController {
    private static final ZoneId SALON_TIME_ZONE = ZoneId.of("America/Vancouver");
    private final OwnerService service;
    private final CurrentOwner currentOwner;
    private final Environment environment;
    private final SalonAnalyticsService analyticsService;
    private final AppointmentRepository appointments;
    private final AppointmentFeedbackService feedbackService;

    private static final String[] DAYS = {
            "Monday", "Tuesday", "Wednesday", "Thursday",
            "Friday", "Saturday", "Sunday"
    };

    public OwnerController(
            OwnerService service,
            CurrentOwner currentOwner,
            Environment environment,
            SalonAnalyticsService salonAnalyticsService,
            AppointmentRepository appointments,
            AppointmentFeedbackService feedbackService) {

        this.service = service;
        this.currentOwner = currentOwner;
        this.environment = environment;
        this.analyticsService = salonAnalyticsService;
        this.appointments = appointments;
        this.feedbackService = feedbackService;
    }

    @InitBinder("salonForm")
    public void profileBinding(WebDataBinder binder) {
        // Identity and ownership always come from the authenticated account.
        binder.setAllowedFields("name", "description", "address", "city", "province", "phone", "email");
    }

    @InitBinder("hoursForm")
    public void hoursBinding(WebDataBinder binder) {
        binder.setAutoGrowCollectionLimit(7);
        binder.setAllowedFields("days[*].open", "days[*].startTime", "days[*].endTime");
    }

    @ModelAttribute
    public void sharedModel(Model model) {
        Salon salon = service.findForOwner(currentOwner.getOwnerId());
        model.addAttribute("salon", salon);
        model.addAttribute("days", DAYS);
        model.addAttribute("signedIn", true);
        boolean demo = environment.matchesProfiles("demo");
        model.addAttribute("demo", demo);
        if (salon != null) {
            model.addAttribute("salonUrl", "/salons/" + salon.getSlug());
        }
    }

    @GetMapping
    public String entry(Model model) {
        if (model.getAttribute("salon") == null) {
            return "redirect:/owner/setup";
        }
        return "redirect:/owner/dashboard";
    }

    @GetMapping("/setup")
    public String setup(Model model) {
        if (model.getAttribute("salon") != null) {
            return "redirect:/owner/dashboard";
        }
        model.addAttribute("salonForm", new SalonForm());
        return page(model, "setup", "Create your salon");
    }

    @PostMapping("/setup")
    public String create(@ModelAttribute("salonForm") SalonForm salonForm, BindingResult errors, Model model,
            RedirectAttributes redirect) {
        if (!service.saveProfile(currentOwner.getOwnerId(), salonForm, true, errors)) {
            return page(model, "setup", "Create your salon");
        }
        redirect.addFlashAttribute("success", "Your salon is created. Add your services next.");
        return "redirect:/owner/dashboard";
    }

    @GetMapping("/dashboard")
    public String dashboard(
            @RequestParam(defaultValue = "30") int range,
            Model model) {

        Salon salon = (Salon) model.getAttribute("salon");

        if (salon == null) {
            return "redirect:/owner/setup";
        }

        if (range != 7 && range != 30) {
            range = 30;
        }

        LocalDate endDate = LocalDate.now(ZoneId.of("America/Vancouver"));
        LocalDate startDate = endDate.minusDays(range - 1);

        int totalAppointments = analyticsService.getTotalAppointments(
                salon.getId(),
                startDate,
                endDate);

        String mostPopularService = analyticsService.getMostPopularService(
                salon.getId(),
                startDate,
                endDate);

        String busiestTime = analyticsService.getBusiestTime(
                salon.getId(),
                startDate,
                endDate);

        String busiestDay = analyticsService.getBusiestDay(
                salon.getId(),
                startDate,
                endDate);

        BigDecimal estimatedRevenue = analyticsService.getEstimatedRevenue(
                salon,
                startDate,
                endDate);

        Map<?, Integer> bookingTrends;

        if (range == 7) {
            bookingTrends = analyticsService.getBookingTrends(
                    salon.getId(),
                    startDate,
                    endDate);
        } else {
            bookingTrends = analyticsService.getWeeklyBookingTrends(
                    salon.getId(),
                    startDate,
                    endDate);
        }

        Map<?, BigDecimal> revenueTrends;

        if (range == 7) {
            revenueTrends = analyticsService.getRevenueTrends(
                    salon.getId(),
                    startDate,
                    endDate);
        } else {
            revenueTrends = analyticsService.getWeeklyRevenueTrends(
                    salon.getId(),
                    startDate,
                    endDate);
        }

        String busiestDayInsight = analyticsService.getBusiestDayInsight(
                salon.getId(),
                startDate,
                endDate);

        String popularServiceInsight = analyticsService.getPopularServiceInsight(
                salon.getId(),
                startDate,
                endDate);

        String bookingTrendInsight = analyticsService.getBookingTrendInsight(
                salon.getId(),
                startDate,
                endDate);

        model.addAttribute("totalAppointments", totalAppointments);
        model.addAttribute("mostPopularService", mostPopularService);
        model.addAttribute("busiestTime", busiestTime);
        model.addAttribute("busiestDay", busiestDay);
        model.addAttribute("estimatedRevenue", estimatedRevenue);
        model.addAttribute("selectedRange", range);
        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);
        int maxBookings = bookingTrends.values()
                .stream()
                .mapToInt(Integer::intValue)
                .max()
                .orElse(0);

        BigDecimal maxRevenue = revenueTrends.values()
                .stream()
                .max(BigDecimal::compareTo)
                .orElse(BigDecimal.ZERO);

        model.addAttribute("maxBookings", maxBookings);
        model.addAttribute("maxRevenue", maxRevenue);
        model.addAttribute("bookingTrends", bookingTrends);
        model.addAttribute("revenueTrends", revenueTrends);
        model.addAttribute("busiestDayInsight", busiestDayInsight);
        model.addAttribute("popularServiceInsight", popularServiceInsight);
        model.addAttribute("bookingTrendInsight", bookingTrendInsight);

        return page(model, "dashboard", "Dashboard");
    }

    @GetMapping("/appointments")
    public String appointments(@RequestParam(defaultValue = "1") int page, Model model) {
        Salon salon = (Salon) model.getAttribute("salon");
        if (salon == null) {
            return "redirect:/owner/setup";
        }
        LocalDateTime now = LocalDateTime.now(SALON_TIME_ZONE);
        LocalDate today = now.toLocalDate();
        LocalDate weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        long todayCount = appointments.countBySalonIdAndAppointmentDate(salon.getId(), today);
        long upcomingCount = appointments.countBySalonIdAndAppointmentDateAfter(salon.getId(), today);
        model.addAttribute("todayAppointmentCount", todayCount);
        model.addAttribute("upcomingAppointmentCount", upcomingCount);
        model.addAttribute("weekAppointmentCount", appointments.countBySalonIdAndAppointmentDateBetween(
                salon.getId(), weekStart, weekStart.plusDays(6)));

        long totalPages = Math.max(1, (todayCount + upcomingCount + 9) / 10);
        int currentPage = (int) Math.max(1, Math.min(page, totalPages));
        var schedule = appointments
                .findBySalonIdAndAppointmentDateGreaterThanEqualOrderByAppointmentDateAscAppointmentTimeAscIdAsc(
                        salon.getId(), today, PageRequest.of(currentPage - 1, 10));
        model.addAttribute("appointments", schedule);
        model.addAttribute("returningAppointmentIds",
                analyticsService.getReturningAppointmentIds(salon.getId(), schedule, now));
        model.addAttribute("currentPage", currentPage);
        model.addAttribute("totalPages", totalPages);
        model.addAttribute("appointmentDate", today.toString());
        model.addAttribute("appointmentDateLabel", today.format(
                DateTimeFormatter.ofPattern("EEEE, MMMM d, uuuu", Locale.CANADA)));
        return page(model, "appointments", "Appointments");
    }

    @GetMapping("/appointments/print")
    public String printTodayAppointments(Model model) {
        Salon salon = (Salon) model.getAttribute("salon");
        if (salon == null) {
            return "redirect:/owner/setup";
        }
        LocalDate today = LocalDate.now(SALON_TIME_ZONE);
        model.addAttribute("appointments", appointments.findBySalonIdAndAppointmentDateOrderByAppointmentTimeAscIdAsc(
                salon.getId(), today));
        model.addAttribute("appointmentDate", today);
        return page(model, "print-appointments", "Today's appointments");
    }

    @GetMapping("/profile")
    public String profile(Model model) {
        Salon salon = (Salon) model.getAttribute("salon");
        if (salon == null) {
            return "redirect:/owner/setup";
        }
        SalonForm form = new SalonForm();
        form.setName(salon.getName());
        form.setDescription(salon.getDescription());
        form.setAddress(salon.getAddress());
        form.setCity(salon.getCity());
        form.setProvince(salon.getProvince());
        form.setPhone(salon.getPhone());
        form.setEmail(salon.getEmail());
        model.addAttribute("salonForm", form);
        model.addAttribute("photoIds", service.getGalleryPhotoIds(salon.getId()));
        return page(model, "profile", "Salon Settings");
    }

    @PostMapping("/profile")
    public String saveProfile(@ModelAttribute("salonForm") SalonForm salonForm, BindingResult errors, Model model,
            RedirectAttributes redirect) {
        if (!service.saveProfile(currentOwner.getOwnerId(), salonForm, false, errors)) {
            Salon salon = (Salon) model.getAttribute("salon");
            if (salon != null) {
                model.addAttribute("photoIds", service.getGalleryPhotoIds(salon.getId()));
            }
            return page(model, "profile", "Salon Settings");
        }
        redirect.addFlashAttribute("success", "Salon profile saved.");
        return "redirect:/owner/profile";
    }

    @PostMapping("/profile/photos")
    public String uploadPhotos(@RequestParam(name = "photos", required = false) List<MultipartFile> photos,
            RedirectAttributes redirect) {
        try {
            service.addGalleryPhotos(currentOwner.getOwnerId(), photos);
            redirect.addFlashAttribute("success", "Photos added to your salon.");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("photoError", ex.getMessage());
        } catch (DataIntegrityViolationException ex) {
            redirect.addFlashAttribute("photoError", "Your gallery changed. Check the available spaces and try again.");
        }
        return "redirect:/owner/profile#salon-photos";
    }

    @PostMapping("/profile/photos/{id}/remove")
    public String removePhoto(@PathVariable UUID id, RedirectAttributes redirect) {
        service.removeGalleryPhoto(currentOwner.getOwnerId(), id);
        redirect.addFlashAttribute("success", "Photo removed.");
        return "redirect:/owner/profile#salon-photos";
    }

    @GetMapping("/services")
    public String services(@RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "") String view, Model model) {
        if (model.getAttribute("salon") == null) {
            return "redirect:/owner/setup";
        }
        model.addAttribute("serviceForm", new ServiceForm());
        if ("add".equals(view)) {
            return page(model, "add-service", "Add Service");
        }
        serviceList(model, page);
        return page(model, "services", "Services");
    }

    @PostMapping("/services")
    public String addService(@ModelAttribute("serviceForm") ServiceForm serviceForm, BindingResult errors, Model model,
            RedirectAttributes redirect) {
        if (!service.addService(currentOwner.getOwnerId(), serviceForm, errors)) {
            return page(model, "add-service", "Add Service");
        }
        redirect.addFlashAttribute("success", "Service added to your menu.");
        Salon salon = service.findForOwner(currentOwner.getOwnerId());
        int lastPage = (salon.getServices().size() + 9) / 10;
        return "redirect:/owner/services?page=" + lastPage;
    }

    @GetMapping("/services/{id}/edit")
    public String editService(@PathVariable String id, Model model) {
        var item = service.findService(currentOwner.getOwnerId(), id);
        ServiceForm form = new ServiceForm();
        form.setName(item.getName());
        form.setPrice(item.getPrice().toPlainString());
        form.setDurationMinutes(item.getDurationMinutes());
        form.setDescription(item.getDescription());
        model.addAttribute("serviceForm", form);
        model.addAttribute("serviceId", id);
        return page(model, "edit-service", "Edit Service");
    }

    @PostMapping("/services/{id}/edit")
    public String updateService(@PathVariable String id, @ModelAttribute("serviceForm") ServiceForm form,
            BindingResult errors, Model model, RedirectAttributes redirect) {
        if (!service.updateService(currentOwner.getOwnerId(), id, form, errors)) {
            model.addAttribute("serviceId", id);
            return page(model, "edit-service", "Edit Service");
        }
        redirect.addFlashAttribute("success", "Service saved.");
        return "redirect:/owner/services";
    }

    @PostMapping("/services/{id}/delete")
    public String deleteService(@PathVariable String id, RedirectAttributes redirect) {
        // Resolve the ID only within the authenticated owner's salon.
        service.deleteService(currentOwner.getOwnerId(), id);
        redirect.addFlashAttribute("success", "Service deleted.");
        return "redirect:/owner/services";
    }

    @GetMapping("/feedback")
    public String feedback(Model model) {
        Salon salon = (Salon) model.getAttribute("salon");
        if (salon == null) {
            return "redirect:/owner/setup";
        }
        List<AppointmentFeedback> feedback = feedbackService.findForSalon(salon.getId());
        model.addAttribute("feedback", feedback);
        model.addAttribute("averageRating", feedbackService.averageRating(feedback));
        return page(model, "feedback", "Customer Feedback");
    }

    @GetMapping("/hours")
    public String hours(Model model) {
        if (model.getAttribute("salon") == null) {
            return "redirect:/owner/setup";
        }
        Salon salon = (Salon) model.getAttribute("salon");
        HoursForm form = new HoursForm();
        // Copy saved values so editing or rejecting input cannot mutate the stored
        // schedule.
        for (OpeningDay saved : salon.getOpeningHours()) {
            OpeningDay day = form.getDays().get(saved.getDayOfWeek() - 1);
            day.setOpen(saved.isOpen());
            if (saved.isOpen()) {
                day.setStartTime(saved.getStartTime());
                day.setEndTime(saved.getEndTime());
            }
        }
        model.addAttribute("hoursForm", form);
        return page(model, "hours", "Availability");
    }

    @PostMapping("/hours")
    public String saveHours(@ModelAttribute("hoursForm") HoursForm hoursForm, BindingResult errors, Model model,
            RedirectAttributes redirect) {
        if (!service.setOpeningHours(currentOwner.getOwnerId(), hoursForm, errors)) {
            return page(model, "hours", "Availability");
        }
        redirect.addFlashAttribute("success", "Weekly opening hours saved.");
        return "redirect:/owner/hours";
    }

    private void serviceList(Model model, int requestedPage) {
        Salon salon = (Salon) model.getAttribute("salon");
        List<SalonService> menu = salon.getServices();
        int total = menu.size();
        int pages = Math.max(1, (total + 9) / 10);
        int current = Math.max(1, Math.min(requestedPage, pages));
        int start = (current - 1) * 10;
        model.addAttribute("servicePage", menu.subList(start, Math.min(start + 10, total)));
        model.addAttribute("currentPage", current);
        model.addAttribute("totalPages", pages);
    }

    private String page(Model model, String section, String title) {
        model.addAttribute("section", section);
        model.addAttribute("title", title);
        return "owner/workspace";
    }

    public static class SalonForm {
        private String name = "";
        private String description = "";
        private String address = "";
        private String city = "";
        private String province = "";
        private String phone = "";
        private String email = "";

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getDescription() {
            return description;
        }

        public void setDescription(String description) {
            this.description = description;
        }

        public String getAddress() {
            return address;
        }

        public void setAddress(String address) {
            this.address = address;
        }

        public String getCity() {
            return city;
        }

        public void setCity(String city) {
            this.city = city;
        }

        public String getProvince() {
            return province;
        }

        public void setProvince(String province) {
            this.province = province;
        }

        public String getPhone() {
            return phone;
        }

        public void setPhone(String phone) {
            this.phone = phone;
        }

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }
    }

    public static class ServiceForm {
        private String name = "";
        private String price = "";
        private String description = "";
        private int durationMinutes = 60;

        public int getDurationMinutes() {
            return durationMinutes;
        }

        public void setDurationMinutes(int durationMinutes) {
            this.durationMinutes = durationMinutes;
        }

        public List<Integer> getDurationOptions() {
            return SalonService.DURATION_OPTIONS;
        }

        public String getDescription() {
            return description;
        }

        public void setDescription(String description) {
            this.description = description;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getPrice() {
            return price;
        }

        public void setPrice(String price) {
            this.price = price;
        }
    }

    public static class HoursForm {
        private List<OpeningDay> days = new ArrayList<>();

        public HoursForm() {
            // Establish seven lines in advance to facilitate page binding.
            // 09:00-17:00 is just the default value of the form.
            // "open" defaults to false and has not been saved yet.
            for (int day = 1; day <= 7; day++) {
                OpeningDay entry = new OpeningDay();
                entry.setDayOfWeek(day);
                entry.setStartTime("09:00");
                entry.setEndTime("17:00");
                days.add(entry);
            }
        }

        public List<OpeningDay> getDays() {
            return days;
        }

        public void setDays(List<OpeningDay> days) {
            this.days = days;
        }
    }
}
