<A extends Appendable> A appendOptions(final A sb, final int width, final Options options, final int leftPad, final int descPad) throws IOException {
        final String lpad = createPadding(leftPad);
        final String dpad = createPadding(descPad);
        final int maxSince = showSince ? determineMaxSinceLength(options) + leftPad : 0;
        final List<StringBuilder> prefixList = new ArrayList<>();
        final List<Option> optList = options.helpOptions();
        if (getOptionComparator() != null) {
            Collections.sort(optList, getOptionComparator());
        }

        int max = 0;
        for (final Option option : optList) {
            final StringBuilder prefix = buildOptionPrefix(option, lpad);
            prefixList.add(prefix);
            max = Math.max(prefix.length() + maxSince, max);
        }

        final int nextLineTabStop = max + descPad;
        if (showSince) {
            appendOptionsHeader(sb, width, nextLineTabStop, max, maxSince, leftPad, lpad);
        }

        final Iterator<StringBuilder> prefixes = prefixList.iterator();
        for (final Iterator<Option> it = optList.iterator(); it.hasNext();) {
            final Option option = it.next();
            final String row = formatOptionRow(option, prefixes.next(), max, maxSince, lpad, dpad);
            appendWrappedText(sb, width, nextLineTabStop, row);
            if (it.hasNext()) {
                sb.append(getNewLine());
            }
        }
        return sb;
    }

    private StringBuilder buildOptionPrefix(final Option option, final String lpad) {
        final StringBuilder prefix = new StringBuilder(lpad);
        if (option.getOpt() == null) {
            prefix.append("   ").append(getLongOptPrefix()).append(option.getLongOpt());
        } else {
            prefix.append(getOptPrefix()).append(option.getOpt());
            if (option.hasLongOpt()) {
                prefix.append(',').append(getLongOptPrefix()).append(option.getLongOpt());
            }
        }
        if (option.hasArg()) {
            appendOptionArgument(prefix, option);
        }
        return prefix;
    }

    private void appendOptionArgument(final StringBuilder prefix, final Option option) {
        final String argName = option.getArgName();
        if (argName != null && argName.isEmpty()) {
            prefix.append(' ');
        } else {
            prefix.append(option.hasLongOpt() ? longOptSeparator : " ");
            prefix.append('<').append(argName != null ? option.getArgName() : getArgName()).append('>');
        }
    }

    private void appendOptionsHeader(final Appendable sb, final int width, final int nextLineTabStop, final int max, final int maxSince,
            final int leftPad, final String lpad) throws IOException {
        final StringBuilder header = new StringBuilder(HEADER_OPTIONS);
        header.append(createPadding(max - maxSince - HEADER_OPTIONS.length() + leftPad)).append(HEADER_SINCE);
        header.append(createPadding(max - header.length())).append(lpad).append(HEADER_DESCRIPTION);
        appendWrappedText(sb, width, nextLineTabStop, header.toString());
        sb.append(getNewLine());
    }

    private String formatOptionRow(final Option option, final StringBuilder prefix, final int max, final int maxSince,
            final String lpad, final String dpad) {
        if (prefix.length() < max) {
            prefix.append(createPadding(max - maxSince - prefix.length()));
            if (showSince) {
                prefix.append(lpad).append(option.getSince() == null ? OptionFormatter.DEFAULT_OPT_PREFIX : option.getSince());
            }
            prefix.append(createPadding(max - prefix.length()));
        }
        prefix.append(dpad);
        if (deprecatedFormatFunction != null && option.isDeprecated()) {
            prefix.append(deprecatedFormatFunction.apply(option).trim());
        } else if (option.getDescription() != null) {
            prefix.append(option.getDescription());
        }
        return prefix.toString();
    }