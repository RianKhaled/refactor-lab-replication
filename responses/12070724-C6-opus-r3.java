public CharSequence pad(final boolean addIndent, final CharSequence text) {
        if (text.length() >= maxWidth) {
            return text;
        }
        switch (alignment) {
        case CENTER:
            return padCenter(addIndent, text);
        case LEFT:
        case RIGHT:
        default: // default should never happen. It is here to keep code coverage happy.
            return padLeftOrRight(addIndent, text);
        }
    }

    private String padCenter(final boolean addIndent, final CharSequence text) {
        final int padLen = centerPadLength(addIndent, text);
        final int left = padLen / 2;
        final String indentPad = Util.repeatSpace(left);
        final String rest = Util.repeatSpace(padLen - left);
        return new StringBuilder().append(indentPad).append(text).append(rest).toString();
    }

    private int centerPadLength(final boolean addIndent, final CharSequence text) {
        if (maxWidth == UNSET_MAX_WIDTH) {
            return addIndent ? indent : 0;
        }
        return maxWidth - text.length();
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
        return assembleLeftOrRight(indentPad, rest, text);
    }

    private String assembleLeftOrRight(final String indentPad, final String rest, final CharSequence text) {
        final StringBuilder sb = new StringBuilder();
        if (alignment == Alignment.LEFT) {
            sb.append(indentPad).append(text).append(rest);
        } else {
            sb.append(indentPad).append(rest).append(text);
        }
        return sb.toString();
    }