package pro.sky.telegrambot.listener;

import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.UpdatesListener;
import com.pengrad.telegrambot.model.Message;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.SendMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import pro.sky.telegrambot.entity.NotificationTask;
import pro.sky.telegrambot.repository.NotificationTaskRepository;
import pro.sky.telegrambot.utils.ConstantsUtil;

import javax.annotation.PostConstruct;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class TelegramBotUpdatesListener implements UpdatesListener {

    private final Logger logger = LoggerFactory.getLogger(TelegramBotUpdatesListener.class);

    @Autowired
    private TelegramBot telegramBot;

    @Autowired
    private NotificationTaskRepository repository;

    @PostConstruct
    public void init() {
        telegramBot.setUpdatesListener(this);
    }

    @Override
    public int process(List<Update> updates) {
        for (Update update : updates) {
            Message message = update.message();
            if (message != null && message.text() != null) {
                handleMessage(message);
            }
        }
        return UpdatesListener.CONFIRMED_UPDATES_ALL;
    }

    private void handleMessage(Message message) {
        String input = message.text();
        Matcher matcher = parseReminder(input);

        if (matcher.find()) {
            try {
                saveToDatabase(
                        message.chat().id(),
                        matcher.group(1),
                        matcher.group(3));
                sendConfirmation(message.chat().id());
            } catch (Exception e) {
                logger.error(ConstantsUtil.SAVE_ERROR_MESSAGE, e.getMessage(), e);
                sendErrorMessage(message.chat().id());
            }
        } else {
            logger.warn("Invalid format of the reminder.");
            sendErrorMessage(message.chat().id());
        }
    }

    private void saveToDatabase(long chatId, String dateTimeStr, String reminderMessage) throws Exception {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(ConstantsUtil.DATE_TIME_FORMAT);
        LocalDateTime scheduledTime = LocalDateTime.parse(dateTimeStr.trim(), formatter);

        NotificationTask task = NotificationTask.builder()
                .chatId(chatId)
                .messageText(reminderMessage)
                .scheduledTime(scheduledTime)
                .build();

        repository.save(task);
    }

    private Matcher parseReminder(String input) {
        Pattern pattern = Pattern.compile(ConstantsUtil.REMINDER_PATTERN);
        return pattern.matcher(input);
    }

    private void sendConfirmation(long chatId) {
        SendMessage message = new SendMessage(chatId, ConstantsUtil.SUCCESS_MESSAGE);
        telegramBot.execute(message);
    }

    private void sendErrorMessage(long chatId) {
        SendMessage message = new SendMessage(chatId, ConstantsUtil.ERROR_MESSAGE);
        telegramBot.execute(message);
    }
}
