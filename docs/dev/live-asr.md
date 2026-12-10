# Live ASR WebSocket Protocol

This document describes the client protocol used by ALVIS for live speech
recognition. It does not prescribe a particular ASR server installation.

## Connection

Open a new WebSocket connection for each press-to-talk session. The default
server port is `10095`. A host-only address uses that default port.

Use a trusted network. Do not expose the ASR service directly to the public
internet. Configure authentication and transport security at the deployment
gateway when traffic crosses an untrusted network.

## Message sequence

1. Optionally send `LANGUAGE:<language name>` before starting. The server
   responds with `language_set`.
2. Send the text message `START`. The server responds with
   `{"event":"started"}`.
3. Send binary audio frames containing 16 kHz, mono, PCM16 audio.
4. Receive JSON transcript updates.
5. Send `STOP` when the user ends the session.
6. The server sends the final transcript update (`is_final: true`) before
   `{"event":"stopped"}`.

## Transcript updates

Transcript messages contain `sentences`, `partial`, and `is_final`.
They may also contain `partial_start_ms` and `duration_ms`.

Each update represents the complete current transcript state. Clients should
replace the displayed transcript state rather than append each update as a
new independent transcript.

## Backend compatibility

A protocol adapter can expose a Fun-ASR-Nano or Qwen3-ASR backend through this
WebSocket interface. Backend-specific request formats remain behind the
adapter; the ALVIS client communicates using the protocol described here.

## Session handling

Create a separate WebSocket connection for each press-to-talk session.
Handle connection errors and unexpected closure as session failures, and do
not treat an incomplete partial transcript as final.
