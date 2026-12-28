package io.github.arthursouto.claraapi.domain.model;

import io.github.arthursouto.claraapi.domain.exceptions.BusinessRuleException;
import io.github.arthursouto.claraapi.domain.exceptions.ConflictException;
import io.github.arthursouto.claraapi.domain.exceptions.InvalidInstallationException;

import java.time.LocalDate;

public record Installation(
        InvitationCode code,
        String customerName,
        LocalDate date,
        Shift shift,
        ChatId chatId,
        InstallationStatus status,
        ConversationStep step,
        Reschedule reschedule) {

    public Installation {
        if (code == null || date == null || shift == null || status == null || step == null) {
            throw new InvalidInstallationException("Installation requires code, date, shift, status and step");
        }
        if (customerName == null || customerName.isBlank()) {
            throw new InvalidInstallationException("Customer name must not be empty");
        }
    }

    public Installation(
            InvitationCode code,
            String customerName,
            LocalDate date,
            Shift shift,
            ChatId chatId,
            InstallationStatus status,
            ConversationStep step) {
        this(code, customerName, date, shift, chatId, status, step, null);
    }

    public Installation linkTo(ChatId target) {
        if (chatId != null && !chatId.equals(target)) {
            throw new ConflictException("Installation is already linked to another chat");
        }
        return new Installation(code, customerName, date, shift, target, status, step, reschedule);
    }

    public Installation askConfirmation() {
        return moveTo(status, ConversationStep.AWAITING_CONFIRMATION);
    }

    /** Asked or about to be asked, and nothing was answered yet. */
    public boolean awaitingAnswer() {
        return status == InstallationStatus.PENDING && (step == ConversationStep.NOT_STARTED
                || step == ConversationStep.AWAITING_CONFIRMATION
                || step == ConversationStep.AWAITING_CONFIRMATION_RETRY);
    }

    /** The conversation stays open: a late answer still counts. */
    public Installation markUnanswered() {
        requireAwaitingConfirmation();
        return moveTo(InstallationStatus.NO_ANSWER, step);
    }

    public Installation confirm() {
        requireAwaitingConfirmation();
        return moveTo(InstallationStatus.CONFIRMED, ConversationStep.FINISHED);
    }

    public Installation askCancellationReason() {
        requireAwaitingConfirmation();
        return moveTo(status, ConversationStep.AWAITING_REASON);
    }

    public Installation cancel() {
        if (step != ConversationStep.AWAITING_REASON) {
            throw new BusinessRuleException("Conversation is not awaiting the cancellation reason");
        }
        return moveTo(InstallationStatus.CANCELLATION_REQUESTED, ConversationStep.FINISHED);
    }

    public Installation forwardToAttendant() {
        requireAwaitingConfirmation();
        return moveTo(InstallationStatus.IN_SERVICE, ConversationStep.FINISHED);
    }

    public Installation askNewDay() {
        requireAwaitingConfirmation();
        return moveTo(status, ConversationStep.AWAITING_DAY);
    }

    public Installation chooseDay(LocalDate day) {
        require(step == ConversationStep.AWAITING_DAY || step == ConversationStep.AWAITING_DAY_RETRY,
                "Conversation is not awaiting the new day");
        return moveTo(status, ConversationStep.AWAITING_SHIFT, new Reschedule(day, null));
    }

    public Installation chooseShift(Shift chosen) {
        require(step == ConversationStep.AWAITING_SHIFT || step == ConversationStep.AWAITING_SHIFT_RETRY,
                "Conversation is not awaiting the new shift");
        return moveTo(status, ConversationStep.AWAITING_RESCHEDULE_REASON, new Reschedule(reschedule.date(), chosen));
    }

    /** Goes back to the day, for when the chosen one passed before the customer finished. */
    public Installation askNewDayAgain() {
        require(reschedule != null && (step == ConversationStep.AWAITING_SHIFT
                        || step == ConversationStep.AWAITING_SHIFT_RETRY
                        || step == ConversationStep.AWAITING_RESCHEDULE_REASON),
                "There is no chosen day to replace");
        return moveTo(status, ConversationStep.AWAITING_DAY, null);
    }

    public Installation requestReschedule() {
        require(step == ConversationStep.AWAITING_RESCHEDULE_REASON,
                "Conversation is not awaiting the reschedule reason");
        return moveTo(InstallationStatus.RESCHEDULE_REQUESTED, ConversationStep.FINISHED);
    }

    /** A confirmed visit goes on only to learn where exactly it is. */
    public Installation askLocation() {
        require(status == InstallationStatus.CONFIRMED && step == ConversationStep.FINISHED,
                "Only a confirmed installation is asked for its location");
        return moveTo(status, ConversationStep.AWAITING_LOCATION);
    }

    public boolean awaitingPlace() {
        return step == ConversationStep.AWAITING_LOCATION || step == ConversationStep.AWAITING_LANDMARK;
    }

    public Installation askLandmark() {
        require(awaitingPlace(), "Conversation is not awaiting the location");
        return moveTo(status, ConversationStep.AWAITING_LANDMARK);
    }

    public Installation finishPlace() {
        require(awaitingPlace(), "Conversation is not awaiting the location");
        return moveTo(status, ConversationStep.FINISHED);
    }

    /** Asks the same question once more and then hands the conversation to an attendant. */
    public Installation misunderstood() {
        return switch (step) {
            case AWAITING_CONFIRMATION -> moveTo(status, ConversationStep.AWAITING_CONFIRMATION_RETRY);
            case AWAITING_DAY -> moveTo(status, ConversationStep.AWAITING_DAY_RETRY);
            case AWAITING_SHIFT -> moveTo(status, ConversationStep.AWAITING_SHIFT_RETRY);
            case AWAITING_CONFIRMATION_RETRY, AWAITING_DAY_RETRY, AWAITING_SHIFT_RETRY ->
                    moveTo(InstallationStatus.IN_SERVICE, ConversationStep.FINISHED);
            default -> throw new BusinessRuleException("There is no question to repeat");
        };
    }

    private void requireAwaitingConfirmation() {
        if (step != ConversationStep.AWAITING_CONFIRMATION
                && step != ConversationStep.AWAITING_CONFIRMATION_RETRY) {
            throw new BusinessRuleException("Conversation is not awaiting confirmation");
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new BusinessRuleException(message);
        }
    }

    private Installation moveTo(InstallationStatus newStatus, ConversationStep newStep) {
        return moveTo(newStatus, newStep, reschedule);
    }

    private Installation moveTo(InstallationStatus newStatus, ConversationStep newStep, Reschedule proposal) {
        return new Installation(code, customerName, date, shift, chatId, newStatus, newStep, proposal);
    }
}
