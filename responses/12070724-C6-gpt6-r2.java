public CharSequence pad(final boolean addIndent, final CharSequence text) {
        if (text.length() >= maxWidth) {
            return text;
        }
        final StringBuilder sb = new StringBuilder();
        switch (alignment) {
        case CENTER:
            appendCenteredPadding(sb, addIndent, text);
            break;
        case LEFT:
        case RIGHT:
        default:
            appendAlignedPadding(sb, addIndent, text);
            break;
        }
        return sb.toString();
    }

    private void appendCenteredPadding(final StringBuilder sb, final boolean addIndent, final CharSequence text) {
        final int padLen;
        if (maxWidth == UNSET_MAX_WIDTH) {
            padLen = addIndent ? indent : 0;
        } else {
            padLen = maxWidth - text.length();
        }
        final int left = padLen / 2;
        final String indentPad = Util.repeatSpace(left);
        final String rest = Util.repeatSpace(padLen - left);
        sb.append(indentPad).append(text).append(rest);
    }

    private void appendAlignedPadding(final StringBuilder sb, final boolean addIndent, final CharSequence text) {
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