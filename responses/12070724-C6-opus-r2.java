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
            return padSide(addIndent, text);
        }
    }

    private int centerPadLength(final boolean addIndent, final CharSequence text) {
        if (maxWidth == UNSET_MAX_WIDTH) {
            return addIndent ? indent : 0;
        }
        return maxWidth - text.length();
    }

    private String padCenter(final boolean addIndent, final CharSequence text) {
        final int padLen = centerPadLength(addIndent, text);
        final int left = padLen / 2;
        final String indentPad = Util.repeatSpace(left);
        final String rest = Util.repeatSpace(padLen - left);
        return new StringBuilder().append(indentPad).append(text).append(rest).toString();
    }

    private String padSide(final boolean addIndent, final CharSequence text) {
        final String indentPad;
        final String rest;
        if (maxWidth == UNSET_MAX_WIDTH) {
            indentPad = addIndent ? Util.repeatSpace(indent) : "";
            rest = "";
        } else {
            final int restLen = maxWidth - text.length();
            final boolean indented = addIndent && restLen >= indent;
            indentPad = indented ? Util.repeatSpace(indent) : "";
            rest = Util.repeatSpace(indented ? restLen - indent : restLen);
        }
        return joinAligned(indentPad, rest, text);
    }

    private String joinAligned(final String indentPad, final String rest, final CharSequence text) {
        final StringBuilder sb = new StringBuilder();
        if (alignment == Alignment.LEFT) {
            sb.append(indentPad).append(text).append(rest);
        } else {
            sb.append(indentPad).append(rest).append(text);
        }
        return sb.toString();
    }