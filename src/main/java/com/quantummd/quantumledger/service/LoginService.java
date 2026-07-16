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
        System.out.println("[LoginService] loginOrRegister started: channel="
                + channel
                + ", externalId=" + externalId);
        Optional<UserChannelIdentity> existing = channelIdentityRepository.findByChannelAndExternalId(channel, externalId);

        if (existing.isPresent()) {
            System.out.println("[LoginService] existing user found: userId=" + existing.get().getUser().getId());
            return new LoginResult(existing.get().getUser(), false);
        }

        System.out.println("[LoginService] creating new user for channel identity");
        User newUser = new User();
        newUser.setMonthlyBudget(BigDecimal.ZERO);
        newUser.setSavingsFloor(BigDecimal.ZERO);
        newUser.setPeriodStartDay(15);
        userRepository.save(newUser);
        System.out.println("[LoginService] new user saved: userId=" + newUser.getId());

        UserChannelIdentity identity = new UserChannelIdentity();
        identity.setUser(newUser);
        identity.setChannel(channel);
        identity.setExternalId(externalId);
        identity.setPendingAction(PendingAction.INITIAL_PROFILE_SETUP);
        channelIdentityRepository.save(identity);
        System.out.println("[LoginService] channel identity saved with pendingAction="
                + identity.getPendingAction());

        return new LoginResult(newUser, true);
    }
}
