package com.bank.bank_backend.controller;

import com.bank.bank_backend.dto.card.CardRequest;
import com.bank.bank_backend.dto.common.MessageResponse;
import com.bank.bank_backend.entity.Card;
import com.bank.bank_backend.entity.Transaction;
import com.bank.bank_backend.security.CustomUserDetails;
import com.bank.bank_backend.service.CardService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/cards")
@Tag(name = "Cards")
public class CardController {

    private final CardService cardService;

    public CardController(CardService cardService) {
        this.cardService = cardService;
    }

    @PostMapping("/create")
    @ResponseStatus(HttpStatus.CREATED)
    public Card createCard(@AuthenticationPrincipal CustomUserDetails user,
                           @RequestBody CardRequest request) {
        return cardService.createCard(user.getUserId(), request);
    }

    @GetMapping
    public List<Card> getUserCards(@AuthenticationPrincipal CustomUserDetails user) {
        return cardService.getUserCards(user.getUserId());
    }

    @GetMapping("/{cardNumber}")
    public Card getCard(@PathVariable String cardNumber) {
        return cardService.getCardByNumber(cardNumber);
    }

    @PostMapping("/debit")
    public Transaction debit(@AuthenticationPrincipal CustomUserDetails user,
                             @RequestBody CardRequest request) {
        return cardService.debit(user.getUserId(), request);
    }

    @PostMapping("/credit")
    public Transaction credit(@AuthenticationPrincipal CustomUserDetails user,
                              @RequestBody CardRequest request) {
        return cardService.credit(user.getUserId(), request);
    }

    @PutMapping("/change-pin")
    public MessageResponse changePin(@RequestBody CardRequest request) {
        return cardService.changePin(request);
    }

    @PutMapping("/block/{cardNumber}")
    public MessageResponse block(@PathVariable String cardNumber) {
        return cardService.blockCard(cardNumber);
    }
}
