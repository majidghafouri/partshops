import test from "node:test";
import assert from "node:assert/strict";
import {
  channelForSound,
  isAudibleNotification,
  soundForType,
} from "../src/lib/notification-sound";

test("soundForType maps notification types to sound channels", () => {
  assert.equal(soundForType("REQUEST_EXPIRED"), "expire");
  assert.equal(soundForType("request_expired"), "expire");
  assert.equal(soundForType("OFFER_ACCEPTED"), "update_order");
  assert.equal(soundForType("REQUEST_CLOSED"), "update_order");
  assert.equal(soundForType("NEW_REQUEST"), "notification");
  assert.equal(channelForSound("expire"), "partshop_expire");
  assert.equal(channelForSound("update_order"), "partshop_update_order");
  assert.equal(channelForSound(undefined), undefined);
});

test("isAudibleNotification recognizes all client notification types", () => {
  for (const type of [
    "NEW_REQUEST",
    "OFFER_RECEIVED",
    "NEW_MESSAGE",
    "REVIEW_RECEIVED",
    "new_message",
    "review_received",
    "REQUEST_EXPIRED",
    "OFFER_ACCEPTED",
    "OFFER_ACCEPTED_CUSTOMER",
    "REQUEST_CANCELLED",
    "request_cancelled",
  ]) {
    assert.equal(isAudibleNotification(type), true, type);
  }
  assert.equal(isAudibleNotification("UNKNOWN"), false);
});
