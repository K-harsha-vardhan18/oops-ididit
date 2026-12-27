package com.emergency.dispatch.repository;

import com.emergency.dispatch.entity.NoticeAck;
import com.emergency.dispatch.entity.enums.PartyRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NoticeAckRepository extends JpaRepository<NoticeAck, Long> {

    List<NoticeAck> findByNoticeId(Long noticeId);

    boolean existsByNoticeIdAndPartyAndOfferId(Long noticeId, PartyRole party, long offerId);
}
