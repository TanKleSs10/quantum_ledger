package com.quantummd.quantumledger.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.quantummd.quantumledger.entity.Channel;
import com.quantummd.quantumledger.entity.FinancialProfile;
import com.quantummd.quantumledger.entity.User;
import com.quantummd.quantumledger.entity.UserChannelIdentity;
import com.quantummd.quantumledger.repository.FinancialProfileRepository;
import com.quantummd.quantumledger.repository.UserChannelIdentityRepository;
import com.quantummd.quantumledger.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class LoginService {
    private static final Logger log = LoggerFactory.getLogger(LoginService.class);
    private final UserRepository userRepository;
    private final FinancialProfileRepository financialProfileRepository;
    private final UserChannelIdentityRepository channelIdentityRepository;


    public LoginService(
            UserRepository userRepository,
            FinancialProfileRepository financialProfileRepository,
            UserChannelIdentityRepository channelIdentityRepository
    ) {
        this.userRepository = userRepository;
        this.financialProfileRepository = financialProfileRepository;
        this.channelIdentityRepository = channelIdentityRepository;
    }

    @Transactional(readOnly = true)
    public Optional<UserChannelIdentity> findIdentity(Channel channel, String externalId) {
        return channelIdentityRepository.findWithUserAndActiveProfileByChannelAndExternalId(channel, externalId);
    }

    @Transactional
    public User saveUser(User user) {
        log.debug("event=user_persist outcome=started");
        User savedUser = userRepository.save(user);
        log.info("event=user_persist outcome=created userId={}", savedUser.getId());
        return savedUser;
    }

    @Transactional
    public UserChannelIdentity saveIdentity(UserChannelIdentity identity) {
        log.debug("event=channel_identity_persist outcome=started userId={} channel={}",
                identity.getUser().getId(), identity.getChannel());
        UserChannelIdentity savedIdentity = channelIdentityRepository.save(identity);
        log.info("event=channel_identity_persist outcome=success channel={} authorizationStatus={}",
                savedIdentity.getChannel(), savedIdentity.getAuthorizationStatus());
        return savedIdentity;
    }

    @Transactional
    public FinancialProfile saveProfile(FinancialProfile profile) {
        FinancialProfile savedProfile = financialProfileRepository.save(profile);
        log.info("event=financial_profile_persist outcome=success profileId={}", savedProfile.getId());
        return savedProfile;
    }

    @Transactional(readOnly = true)
    public Optional<FinancialProfile> findOwnedActiveProfile(Long profileId, User user) {
        return financialProfileRepository.findByIdAndUserAndActiveTrue(profileId, user);
    }

    @Transactional(readOnly = true)
    public List<FinancialProfile> findActiveProfiles(User user) {
        return financialProfileRepository.findByUserAndActiveTrueOrderByNameAsc(user);
    }
}
