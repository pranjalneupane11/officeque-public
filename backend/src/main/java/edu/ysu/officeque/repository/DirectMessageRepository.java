package edu.ysu.officeque.repository;

import java.util.List;
import edu.ysu.officeque.domain.DirectMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DirectMessageRepository extends JpaRepository<DirectMessage, Long> {
    @Query("select m from DirectMessage m where (m.senderId = :a and m.recipientId = :b) or " +
           "(m.senderId = :b and m.recipientId = :a) order by m.sentAt asc, m.id asc")
    List<DirectMessage> conversation(@Param("a") Long a, @Param("b") Long b);

    @Query("select m from DirectMessage m where m.senderId = :u or m.recipientId = :u order by m.sentAt desc, m.id desc")
    List<DirectMessage> involving(@Param("u") Long userId);

    long countByRecipientIdAndReadAtIsNull(Long recipientId);
}
