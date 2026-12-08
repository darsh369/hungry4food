package com.sapient.hfforderservice.dto;

/**
 * Body for the mock payment step. There is no real card or UPI data here on purpose:
 * this project uses a simulated gateway. Set simulateFailure=true to test the failure path.
 */
public record PayRequest(boolean simulateFailure) {
}
