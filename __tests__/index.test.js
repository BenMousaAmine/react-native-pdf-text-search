const NATIVE = 'PdfTextSearch';

function loadWithNative(nativeModule) {
  let api;
  jest.isolateModules(() => {
    jest.doMock('react-native', () => ({
      NativeModules: nativeModule ? { [NATIVE]: nativeModule } : {},
    }));
    api = require('../src/index.js');
  });
  return api;
}

function fakeNative(result = { matches: [] }) {
  return { searchPDF: jest.fn().mockResolvedValue(result) };
}

describe('searchPDF', () => {
  afterEach(() => {
    jest.resetModules();
    jest.clearAllMocks();
  });

  it('forwards path, query and options to the native module', async () => {
    const native = fakeNative();
    const { searchPDF } = loadWithNative(native);

    await searchPDF('/tmp/a.pdf', 'term', { caseSensitive: true, startPage: 2 });

    expect(native.searchPDF).toHaveBeenCalledWith('/tmp/a.pdf', 'term', {
      caseSensitive: true,
      startPage: 2,
    });
  });

  it('defaults options to an empty object when omitted', async () => {
    const native = fakeNative();
    const { searchPDF } = loadWithNative(native);

    await searchPDF('/tmp/a.pdf', 'term');

    expect(native.searchPDF).toHaveBeenCalledWith('/tmp/a.pdf', 'term', {});
  });

  it('resolves with whatever the native module returns', async () => {
    const payload = {
      matches: [
        { page: 1, text: 'term', rects: [{ x: 0.1, y: 0.2, width: 0.3, height: 0.02 }] },
      ],
    };
    const { searchPDF } = loadWithNative(fakeNative(payload));

    await expect(searchPDF('/tmp/a.pdf', 'term')).resolves.toEqual(payload);
  });

  it('propagates a native rejection instead of swallowing it', async () => {
    const native = {
      searchPDF: jest.fn().mockRejectedValue(
        Object.assign(new Error('No PDF at /nope.pdf'), { code: 'E_FILE_NOT_FOUND' }),
      ),
    };
    const { searchPDF } = loadWithNative(native);

    await expect(searchPDF('/nope.pdf', 'term')).rejects.toMatchObject({
      code: 'E_FILE_NOT_FOUND',
    });
  });

  it('rejects with a build hint when the native module is missing', async () => {
    const { searchPDF } = loadWithNative(null);

    await expect(searchPDF('/tmp/a.pdf', 'term')).rejects.toThrow(
      /native module not found/,
    );
  });

  it('never throws synchronously, so callers can rely on .catch', () => {
    const { searchPDF } = loadWithNative(null);

    const returned = searchPDF('/tmp/a.pdf', 'term');

    expect(returned).toBeInstanceOf(Promise);
    returned.catch(() => {});
  });

  it('exposes searchPDF on the default export too', async () => {
    const native = fakeNative();
    const api = loadWithNative(native);

    await api.default.searchPDF('/tmp/a.pdf', 'term');

    expect(native.searchPDF).toHaveBeenCalled();
  });
});
