package com.tuckersoft.tropelcare.service;

import com.tuckersoft.tropelcare.entity.NotificationLog;
import com.tuckersoft.tropelcare.entity.Tropel;
import com.tuckersoft.tropelcare.entity.TropelSignal;
import com.tuckersoft.tropelcare.enums.NotifStatus;
import com.tuckersoft.tropelcare.enums.SignalStatus;
import com.tuckersoft.tropelcare.event.TropelSignalCreatedEvent;
import com.tuckersoft.tropelcare.repository.NotificationLogRepository;
import com.tuckersoft.tropelcare.repository.TropelSignalRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Instant;

@Component
public class TropelSignalNotificationListener {
    private static final Logger log = LoggerFactory.getLogger(TropelSignalNotificationListener.class);

    private final TropelSignalRepository signalRepository;
    private final NotificationLogRepository notificationLogRepository;
    private final JavaMailSender mailSender;

    public TropelSignalNotificationListener(
            TropelSignalRepository signalRepository,
            NotificationLogRepository notificationLogRepository,
            JavaMailSender mailSender
    ) {
        this.signalRepository = signalRepository;
        this.notificationLogRepository = notificationLogRepository;
        this.mailSender = mailSender;
    }

    @Async("tropelTaskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handleSignalCreated(TropelSignalCreatedEvent event) {
        TropelSignal signal = signalRepository.findById(event.signalId())
                .orElseThrow(() -> new IllegalStateException("Signal no encontrada después del commit: " + event.signalId()));

        signal.setStatus(SignalStatus.PROCESANDO);
        signal.setUpdatedAt(Instant.now());
        signalRepository.save(signal);

        String recipient = signal.getGuardian().getNotificationEmail();
        String subject = buildSubject(signal);
        NotificationLog notificationLog = new NotificationLog();
        notificationLog.setSignal(signal);
        notificationLog.setRecipientEmail(recipient);
        notificationLog.setSubject(subject);
        notificationLog.setCreatedAt(Instant.now());

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(recipient);
            message.setSubject(subject);
            message.setText(buildBody(signal));
            mailSender.send(message);

            signal.setStatus(SignalStatus.ATENDIDA);
            notificationLog.setNotifStatus(NotifStatus.SENT);
            notificationLog.setSentAt(Instant.now());
        } catch (Exception ex) {
            signal.setStatus(SignalStatus.ERROR);
            notificationLog.setNotifStatus(NotifStatus.FAILED);
            notificationLog.setErrorMessage(ex.getMessage());
            log.error("Error enviando email TropelCare para signal {}", signal.getId(), ex);
        }

        signal.setUpdatedAt(Instant.now());
        signalRepository.save(signal);
        notificationLogRepository.save(notificationLog);

        System.out.println("[TROPEL-LOG] Signal ID: " + signal.getId()
                + " | Tropel: " + signal.getTropel().getName()
                + " | Type: " + signal.getSignalType()
                + " | Severity: " + signal.getSeverity()
                + " | Unit: " + signal.getAssignedUnit()
                + " | Thread: " + Thread.currentThread().getName()
                + " | Status: " + signal.getStatus());
    }

    private String buildSubject(TropelSignal signal) {
        return "[TROPELCARE] " + signal.getSignalType() + " detectada en "
                + signal.getTropel().getName() + " | Severidad " + signal.getSeverity();
    }

    private String buildBody(TropelSignal signal) {
        Tropel tropel = signal.getTropel();
        return "Hola " + signal.getGuardian().getDisplayName() + ",\n\n"
                + "Tu Tropel ha emitido una señal que requiere atención.\n\n"
                + "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n"
                + "Señal ID         : #" + signal.getId() + "\n"
                + "Tropel           : " + tropel.getName() + " (" + tropel.getSpecies() + ")\n"
                + "Tipo de señal    : " + signal.getSignalType() + "\n"
                + "Severidad        : " + signal.getSeverity() + "\n"
                + "Unidad asignada  : " + signal.getAssignedUnit() + "\n"
                + "Acción sugerida  : " + signal.getRecommendedAction() + "\n"
                + "Estado vital     : " + tropel.getVitalState() + "\n"
                + "Nivel de energía : " + tropel.getEnergyLevel() + "/100\n"
                + "Índice de caos   : " + tropel.getChaosIndex() + "/100\n"
                + "Etapa mutación   : " + tropel.getMutationStage() + "/5\n"
                + "Registrada       : " + signal.getCreatedAt() + "\n"
                + "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n\n"
                + "Señal original:\n"
                + "\"" + signal.getRawContent() + "\"\n\n"
                + "— TropelCare Signal Engine, Tuckersoft";
    }
}
