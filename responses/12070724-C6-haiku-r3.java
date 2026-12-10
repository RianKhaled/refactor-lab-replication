public CharSequence pad(final boolean addIndent, final CharSequence text) {
        if (text.length() >= maxWidth) {
            return text;
        }
        final StringBuilder sb = new StringBuilder();
        switch (alignment) {
        case CENTER:
            appendCenteredPadding(addIndent, text, sb);
            break;
        case LEFT:
        case RIGHT:
        default: // default should never happen. It is here to keep code coverage happy.
            appendLeftOrRightPadding(addIndent, text, sb);
            break;
        }
        return sb.toString();
    }

    private void appendCenteredPadding(final boolean addIndent, final CharSequence text, final StringBuilder sb) {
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

    private void appendLeftOrRightPadding(final boolean addIndent, final CharSequence text, final StringBuilder sb) {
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