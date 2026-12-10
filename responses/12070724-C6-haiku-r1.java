public CharSequence pad(final boolean addIndent, final CharSequence text) {
        if (text.length() >= maxWidth) {
            return text;
        }
        switch (alignment) {
        case CENTER:
            return padCenter(addIndent, text);
        case LEFT:
        case RIGHT:
        default:
            return padLeftOrRight(addIndent, text);
        }
    }

    private String padCenter(final boolean addIndent, final CharSequence text) {
        int padLen;
        if (maxWidth == UNSET_MAX_WIDTH) {
            padLen = addIndent ? indent : 0;
        } else {
            padLen = maxWidth - text.length();
        }
        final int left = padLen / 2;
        final StringBuilder sb = new StringBuilder();
        sb.append(Util.repeatSpace(left)).append(text).append(Util.repeatSpace(padLen - left));
        return sb.toString();
    }

    private String padLeftOrRight(final boolean addIndent, final CharSequence text) {
        final String indentPad;
        final String rest;
        if (maxWidth == UNSET_MAX_WIDTH) {
            indentPad = addIndent ? Util.repeatSpace(indent) : "";
            rest = "";
        } else {
            int restLen = maxWidth - text.length();
            if (addIndent && restLen >= indent) {
                indentPad = Util.repeatSpace(indent);
                restLen -= indent;
            } else {
                indentPad = "";
            }
            rest = Util.repeatSpace(restLen);
        }
        final StringBuilder sb = new StringBuilder();
        if (alignment == Alignment.LEFT) {
            sb.append(indentPad).append(text).append(rest);
        } else {
            sb.append(indentPad).append(rest).append(text);
        }
        return sb.toString();
    }