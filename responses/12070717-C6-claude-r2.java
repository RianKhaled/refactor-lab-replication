public CharSequence pad(final boolean addIndent, final CharSequence text) {
        if (text.length() >= maxWidth) {
            return text;
        }
        final StringBuilder sb = new StringBuilder();
        switch (alignment) {
        case CENTER:
            padCenter(sb, addIndent, text);
            break;
        case LEFT:
        case RIGHT:
        default: // default should never happen. It is here to keep code coverage happy.
            padLeftOrRight(sb, addIndent, text);
            break;
        }
        return sb.toString();
    }

    private void padCenter(final StringBuilder sb, final boolean addIndent, final CharSequence text) {
        final int padLen = centerPadLength(addIndent, text);
        final int left = padLen / 2;
        final String indentPad = Util.repeatSpace(left);
        final String rest = Util.repeatSpace(padLen - left);
        sb.append(indentPad).append(text).append(rest);
    }

    private int centerPadLength(final boolean addIndent, final CharSequence text) {
        if (maxWidth == UNSET_MAX_WIDTH) {
            return addIndent ? indent : 0;
        }
        return maxWidth - text.length();
    }

    private void padLeftOrRight(final StringBuilder sb, final boolean addIndent, final CharSequence text) {
        final String indentPad = leftRightIndentPad(addIndent, text);
        final String rest = leftRightRest(addIndent, text);
        if (alignment == Alignment.LEFT) {
            sb.append(indentPad).append(text).append(rest);
        } else {
            sb.append(indentPad).append(rest).append(text);
        }
    }

    private boolean indentFits(final boolean addIndent, final CharSequence text) {
        return addIndent && maxWidth - text.length() >= indent;
    }

    private String leftRightIndentPad(final boolean addIndent, final CharSequence text) {
        if (maxWidth == UNSET_MAX_WIDTH) {
            return addIndent ? Util.repeatSpace(indent) : "";
        }
        return indentFits(addIndent, text) ? Util.repeatSpace(indent) : "";
    }

    private String leftRightRest(final boolean addIndent, final CharSequence text) {
        if (maxWidth == UNSET_MAX_WIDTH) {
            return "";
        }
        int restLen = maxWidth - text.length();
        if (indentFits(addIndent, text)) {
            restLen -= indent;
        }
        return Util.repeatSpace(restLen);
    }