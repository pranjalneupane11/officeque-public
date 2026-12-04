package edu.ysu.officeque.service;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import edu.ysu.officeque.domain.FacultyProfile;
import edu.ysu.officeque.domain.MeetingRecord;
import edu.ysu.officeque.domain.Role;
import edu.ysu.officeque.domain.UserAccount;
import edu.ysu.officeque.repository.FacultyProfileRepository;
import edu.ysu.officeque.repository.MeetingRecordRepository;
import edu.ysu.officeque.repository.UserAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Visit history for completed queue visits and appointments (FR-22). */
@Service
public class HistoryService {
    private final MeetingRecordRepository records;
    private final UserAccountRepository users;
    private final FacultyProfileRepository faculty;

    public HistoryService(MeetingRecordRepository records, UserAccountRepository users, FacultyProfileRepository faculty) {
        this.records = records;
        this.users = users;
        this.faculty = faculty;
    }

    @Transactional(readOnly = true)
    public List<Views.HistoryView> forUser(UserAccount u) {
        List<MeetingRecord> rows = u.getRole() == Role.FACULTY
                ? records.findByFacultyIdOrderByEndedAtDesc(u.getFacultyProfileId())
                : u.getRole() == Role.STUDENT ? records.findByStudentIdOrderByEndedAtDesc(u.getId()) : List.of();
        Map<Long, UserAccount> students = users.findAllById(rows.stream().map(MeetingRecord::getStudentId).distinct().toList())
                .stream().collect(Collectors.toMap(UserAccount::getId, Function.identity()));
        Map<Long, FacultyProfile> profs = faculty.findAllById(rows.stream().map(MeetingRecord::getFacultyId).distinct().toList())
                .stream().collect(Collectors.toMap(FacultyProfile::getId, Function.identity()));
        return rows.stream().map(r -> new Views.HistoryView(r.getId(), r.getSource(), r.getStudentId(),
                students.containsKey(r.getStudentId()) ? students.get(r.getStudentId()).getFullName() : "Student",
                r.getFacultyId(), profs.containsKey(r.getFacultyId()) ? profs.get(r.getFacultyId()).getName() : "Faculty",
                r.getReason(), r.getStartedAt(), r.getEndedAt())).toList();
    }
}
