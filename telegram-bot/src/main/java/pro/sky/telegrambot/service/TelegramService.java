package pro.sky.telegrambot.service;

import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.request.SendMessage;
import pro.sky.telegrambot.entity.NotificationTask;
import pro.sky.telegrambot.repository.NotificationTaskRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class TelegramService {

    @Autowired
    private NotificationTaskRepository repository;

    @Autowired
    private TelegramBot telegramBot;

    @Scheduled(cron = "0 */1 * * * *")
    public void sendNotifications() {
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES);
        List<NotificationTask> tasks = repository.findByScheduledTime(now);

        for (NotificationTask task : tasks) {
            try {
                SendMessage message = new SendMessage(task.getChatId(), task.getMessageText());
                telegramBot.execute(message);

                repository.delete(task);
            } catch (Exception ex) {
                System.err.println("Ошибка отправки уведомления: " + ex.getMessage());
            }
        }
    }
}