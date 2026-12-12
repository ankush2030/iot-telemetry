package com.ankush.iot.platform.identity.service;

import com.ankush.iot.platform.identity.entity.AppUser;
import com.ankush.iot.platform.identity.entity.UserType;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AuthorityService {

    public List<String> authoritiesFor(AppUser user) {
        if (user.getUserType() == UserType.PLATFORM) {
            return List.of("PLATFORM_ADMIN");
        }
        return List.of();
    }
}
