package com.rahim.agentgpt.agent.exception;

public class MaxToolRoundsExceededException extends RuntimeException {

    public MaxToolRoundsExceededException(String message) {
        super(message);
    }
}
