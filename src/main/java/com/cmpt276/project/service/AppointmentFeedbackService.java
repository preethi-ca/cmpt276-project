package com.cmpt276.project.service;

import com.cmpt276.project.model.Appointment;
import com.cmpt276.project.model.AppointmentFeedback;
import com.cmpt276.project.repository.AppointmentFeedbackRepository;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

@Service
public class AppointmentFeedbackService {
    private final AppointmentFeedbackRepository feedbackRepository;

    public AppointmentFeedbackService(AppointmentFeedbackRepository feedbackRepository) {
        this.feedbackRepository = feedbackRepository;
    }

    public boolean isOver(Appointment appointment) {
        return isOver(appointment, LocalDateTime.now(ZoneId.of("America/Vancouver")));
    }

    boolean isOver(Appointment appointment, LocalDateTime now) {
        return appointment.getEndDateTime().isBefore(now);
    }

    public boolean hasFeedback(int appointmentId) {
        return feedbackRepository.existsByAppointmentId(appointmentId);
    }

    public List<AppointmentFeedback> findForSalon(String salonId) {
        return feedbackRepository.findBySalonIdOrderByCreatedAtDesc(salonId);
    }

    public double averageRating(List<AppointmentFeedback> feedback) {
        if (feedback.isEmpty()) {
            return 0;
        }
        int total = 0;
        for (AppointmentFeedback item : feedback) {
            total += item.getRating();
        }
        return (double) total / feedback.size();
    }

    public AppointmentFeedback saveFeedback(Appointment appointment, int rating, String comment) {
        if (!isOver(appointment)) {
            throw new IllegalArgumentException("You can leave feedback after your appointment is over.");
        }
        if (hasFeedback(appointment.getId())) {
            throw new IllegalArgumentException("You already sent feedback for this appointment.");
        }
        if (rating < 1 || rating > 5) {
            throw new IllegalArgumentException("Pick a rating from 1 to 5.");
        }
        if (comment != null) {
            comment = comment.trim();
            if (comment.isEmpty()) {
                comment = null;
            }
        }
        if (comment != null && comment.length() > 500) {
            throw new IllegalArgumentException("Your comment can be up to 500 characters.");
        }
        try {
            return feedbackRepository.saveAndFlush(new AppointmentFeedback(appointment, rating, comment));
        } catch (DataIntegrityViolationException e) {
            // a double click can get past hasFeedback before the first save lands
            throw new IllegalArgumentException("You already sent feedback for this appointment.");
        }
    }
}
