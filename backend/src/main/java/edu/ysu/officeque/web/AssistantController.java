package edu.ysu.officeque.web;

import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import edu.ysu.officeque.service.DirectoryService;
import edu.ysu.officeque.service.Views;
import org.springframework.web.bind.annotation.*;

/** Free, offline, rule-based help assistant. It answers from OfficeQue data only; no external AI service. */
@RestController
@RequestMapping("/api/assistant")
public class AssistantController {
    private final DirectoryService directory;

    public AssistantController(DirectoryService directory) { this.directory = directory; }

    public record AskRequest(String question) { }

    @PostMapping("/ask")
    public Map<String, String> ask(@RequestBody AskRequest input) {
        if (input.question() == null || input.question().isBlank() || input.question().length() > 500) {
            throw new IllegalArgumentException("Ask a question under 500 characters");
        }
        String q = input.question().toLowerCase(Locale.ROOT);
        List<Views.FacultyCard> faculty = directory.search(null, null);
        for (Views.FacultyCard f : faculty) {
            String last = f.name().replaceAll("[.,]", "").trim();
            last = last.substring(last.lastIndexOf(' ') + 1).toLowerCase(Locale.ROOT);
            if (last.length() > 2 && q.contains(last)) {
                var d = directory.detail(f.id());
                StringBuilder sb = new StringBuilder(f.name() + " — " + (f.office() == null ? "office not listed" : f.office()) + ". ");
                if (d.hours().isEmpty()) sb.append("No weekly hours are posted. ");
                for (Views.Hour h : d.hours()) {
                    sb.append(h.dayOfWeek().getDisplayName(TextStyle.SHORT, Locale.US)).append(' ')
                      .append(h.startTime()).append('–').append(h.endTime()).append(" (")
                      .append(h.mode().replace('_', ' ').toLowerCase(Locale.ROOT)).append("); ");
                }
                if (d.officeHoursNote() != null) sb.append(d.officeHoursNote()).append(' ');
                sb.append(f.queue().active() ? "The live queue is open now with " + f.queue().waiting() + " waiting."
                        : "The live queue is closed right now.");
                return Map.of("answer", sb.toString().trim());
            }
        }
        String answer;
        if (q.contains("open") || q.contains("available") || q.contains("now")) {
            var open = faculty.stream().filter(f -> f.queue().active()).map(Views.FacultyCard::name).toList();
            answer = open.isEmpty() ? "No faculty queue is open right now. You can still book an appointment or send a message."
                    : "Queues open right now: " + String.join(", ", open) + ".";
        } else if (q.contains("queue") || q.contains("wait") || q.contains("line")) {
            answer = "Open Faculty, choose a professor whose queue is open, add a short reason and select Join queue. "
                    + "Your position and estimated wait update automatically; you can leave while you are waiting.";
        } else if (q.contains("appointment") || q.contains("book") || q.contains("schedule")) {
            answer = "Go to Appointments, choose a professor and a date, then pick a free time slot. Requests stay Pending "
                    + "until the professor confirms. Times that are already taken cannot be booked.";
        } else if (q.contains("announce") || q.contains("notice")) {
            answer = "Announcements lists notices from every professor. Urgent and pinned notices appear first, and you also get a notification.";
        } else if (q.contains("file") || q.contains("attach") || q.contains("upload")) {
            answer = "In Messages, use the paperclip to attach a PDF, Word, PowerPoint, Excel, text or image file up to 10 MB. "
                    + "Only you and the professor can download chat attachments.";
        } else if (q.contains("message") || q.contains("chat") || q.contains("email")) {
            answer = "Open Messages, select a professor (or New message), and type your question. Conversations are private to the two of you.";
        } else if (q.contains("password") || q.contains("login") || q.contains("sign")) {
            answer = "Sign in with your YSU email. Students can create an account with an @student.ysu.edu address; "
                    + "faculty accounts are created by the administrator. Change your password under Settings.";
        } else if (q.contains("hour")) {
            answer = "Ask about a specific professor, for example “When are Dr. North's office hours?”, or open Faculty to browse every schedule.";
        } else {
            answer = "I can help with office hours, the live queue, appointments, announcements, messages and files. "
                    + "Try “Who is available now?” or “When are Dr. West's office hours?”";
        }
        return Map.of("answer", answer);
    }
}
