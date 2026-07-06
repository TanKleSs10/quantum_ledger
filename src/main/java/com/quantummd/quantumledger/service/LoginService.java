package com.quantummd.quantumledger.service;

import com.quantummd.quantumledger.entity.Channel;
import com.quantummd.quantumledger.entity.PendingAction;
import com.quantummd.quantumledger.entity.User;
import com.quantummd.quantumledger.entity.UserChannelIdentity;
import com.quantummd.quantumledger.repository.UserChannelIdentityRepository;
import com.quantummd.quantumledger.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Optional;

@Service
public class LoginService {
    private final UserRepository userRepository;
    private final UserChannelIdentityRepository channelIdentityRepository;


    public LoginService(UserRepository userRepository, UserChannelIdentityRepository channelIdentityRepository) {
        this.userRepository = userRepository;
        this.channelIdentityRepository = channelIdentityRepository;
    }

    @Transactional
    public LoginResult loginOrRegister(Channel channel, String externalId) {
        Optional<UserChannelIdentity> existing = channelIdentityRepository.findByChannelAndExternalId(channel, externalId);

        if (existing.isPresent()) {
            return new LoginResult(existing.get().getUser(), false);
        }

        User newUser = new User();
        newUser.setMonthlyBudget(BigDecimal.ZERO);
        newUser.setSavingsFloor(BigDecimal.ZERO);
        newUser.setPeriodStartDay(15);
        userRepository.save(newUser);

        UserChannelIdentity identity = new UserChannelIdentity();
        identity.setUser(newUser);
        identity.setChannel(channel);
        identity.setExternalId(externalId);
        identity.setPendingAction(PendingAction.INITIAL_PROFILE_SETUP);
        channelIdentityRepository.save(identity);

        return new LoginResult(newUser, true);
    }
}
