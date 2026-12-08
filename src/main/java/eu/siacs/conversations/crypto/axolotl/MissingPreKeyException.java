package eu.siacs.conversations.crypto.axolotl;

import org.signal.libsignal.protocol.SignalProtocolAddress;

/**
 * A PreKey message named a prekey (one-time EC, one-time KEM or signed) that this device no longer
 * holds, and no session matches its base key.
 *
 * <p>The usual cause is two initiators picking the same one-time prekey from a bundle that could
 * not be refilled while we were offline: PEP serves every fetcher the same list, so the first
 * PreKey message consumes the key and the second can never be decrypted. Without healing, the
 * second sender keeps sending on its dead session until we happen to write to them.
 *
 * <p>The message itself stays lost (the key is gone by design); healing rebuilds the session so
 * later messages decrypt. Like every OMEMO2 heal, callers heal only for senders we have a
 * relationship with (see MessageParser.parseOmemo2Chat): the payload never decrypted, and the
 * {@code <pq-auth>} check that ran before libsignal only proves the sender holds the identity it
 * names, which anyone can generate. Answering a stranger would reveal that this device is online.
 */
public class MissingPreKeyException extends BrokenSessionException {

    public MissingPreKeyException(SignalProtocolAddress address, Exception e) {
        super(address, e);
    }
}
