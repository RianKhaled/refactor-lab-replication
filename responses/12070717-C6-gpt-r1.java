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
        default:
            appendSideAligned(sb, addIndent, text);
            break;
        }
        return sb.toString();
    }

    private void appendCentered(final StringBuilder sb, final boolean addIndent, final CharSequence text) {
        final int padLen;
        if (maxWidth == UNSET_MAX_WIDTH) {
            padLen = addIndent ? indent : 0;
        } else {
            padLen = maxWidth - text.length();
        }
        final int left = padLen / 2;
        final String leftPad = Util.repeatSpace(left);
        final String rightPad = Util.repeatSpace(padLen - left);
        sb.append(leftPad).append(text).append(rightPad);
    }

    private void appendSideAligned(final StringBuilder sb, final boolean addIndent, final CharSequence text) {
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