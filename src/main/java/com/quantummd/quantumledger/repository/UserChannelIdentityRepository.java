package com.quantummd.quantumledger.repository;

import com.quantummd.quantumledger.entity.Channel;
import com.quantummd.quantumledger.entity.UserChannelIdentity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserChannelIdentityRepository extends JpaRepository<UserChannelIdentity, Long> {
    Optional<UserChannelIdentity> findByChannelAndExternalId(Channel channel, String external_id);
}
