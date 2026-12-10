public CharSequence pad(final boolean addIndent, final CharSequence text) {
        if (text.length() >= maxWidth) {
            return text;
        }
        final StringBuilder sb = new StringBuilder();
        switch (alignment) {
        case CENTER:
            appendCentered(sb, addIndent, text);
            break;
        case LEFT:
        case RIGHT:
        default: // default should never happen. It is here to keep code coverage happy.
            appendAligned(sb, addIndent, text);
            break;
        }
        return sb.toString();
    }

    private void appendCentered(final StringBuilder sb, final boolean addIndent, final CharSequence text) {
        final int padLen = centerPadLength(addIndent, text);
        final int left = padLen / 2;
        sb.append(Util.repeatSpace(left)).append(text).append(Util.repeatSpace(padLen - left));
    }

    private int centerPadLength(final boolean addIndent, final CharSequence text) {
        if (maxWidth == UNSET_MAX_WIDTH) {
            return addIndent ? indent : 0;
        }
        return maxWidth - text.length();
    }

    private void appendAligned(final StringBuilder sb, final boolean addIndent, final CharSequence text) {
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

        if (alignment == Alignment.LEFT) {
            sb.append(indentPad).append(text).append(rest);
        } else {
            sb.append(indentPad).append(rest).append(text);
        }
    }