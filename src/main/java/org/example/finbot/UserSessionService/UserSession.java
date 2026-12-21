package org.example.finbot.UserSessionService;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.stereotype.Service;

@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class UserSession {

    private Long lastTransactionId;

    private Long chatId;

}
